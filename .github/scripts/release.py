"""Release packaging and publishing for MineGo. No network calls during prepare/verify."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import sys
import tomllib
import urllib.error
import urllib.request
import uuid
import zipfile

MODRINTH = "https://api.modrinth.com/v2"
CURSEFORGE = "https://minecraft.curseforge.com/api"
USER_AGENT = "Wxwind/MineGo-release (https://github.com/Wxwind/minego)"
TAG = re.compile(r"v(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)")


def release_config(tag, properties=Path("gradle.properties")):
    if not TAG.fullmatch(tag):
        raise ValueError("Expected a stable release tag vX.Y.Z, e.g. v0.1.0")
    props = dict(line.split("=", 1) for line in properties.read_text(encoding="utf-8-sig").splitlines()
                 if "=" in line and not line.lstrip().startswith("#"))
    version = props["mod_version"].strip()
    minecraft = props["minecraft_version"].strip()
    if tag != "v" + version:
        raise ValueError(f"Tag {tag} does not match mod_version={version}")
    if not re.fullmatch(r"[0-9]+\.[0-9]+(\.[0-9]+)?", minecraft):
        raise ValueError("Unexpected Minecraft version")
    if props["mod_id"].strip() != "minego_ui":
        raise ValueError("Unexpected mod_id")
    return {"tag": tag, "version": version, "minecraft": minecraft,
            "filename": f"minego-neoforge-{minecraft}-{version}.jar"}


def digest(path, kind="sha256"):
    return hashlib.new(kind, path.read_bytes()).hexdigest()


def prepare(tag, destination, notes, properties=Path("gradle.properties"), libs=Path("build/libs")):
    info = release_config(tag, properties)
    source = libs / info["filename"]
    with zipfile.ZipFile(source) as jar:
        metadata = tomllib.loads(jar.read("META-INF/neoforge.mods.toml").decode("utf-8"))
        if not any(m["modId"] == "minego_ui" and m["version"] == info["version"] and m["displayName"] == "MineGo UI" for m in metadata["mods"]):
            raise ValueError("JAR metadata version or mod ID does not match tag")
        dependencies = metadata["dependencies"]["minego_ui"]
        if not any(d["modId"] == "minecraft" and d["versionRange"] == f'[{info["minecraft"]}]'
                   for d in dependencies):
            raise ValueError("JAR Minecraft dependency does not match publishing metadata")
        if not any(d["modId"] == "neoforge" and d["type"] == "required" for d in dependencies):
            raise ValueError("Expected NeoForge mod")
        if any("/testing/" in n or "ClientTest" in n for n in jar.namelist()):
            raise ValueError("Test code must not be published")
    destination.mkdir(parents=True, exist_ok=True)
    final = destination / source.name
    shutil.copyfile(source, final)
    info["sha256"] = digest(final)
    info["sha512"] = digest(final, "sha512")
    (destination / "manifest.json").write_text(json.dumps(info, indent=2) + "\n", encoding="utf-8")
    (destination / "SHA256SUMS").write_text(f'{info["sha256"]}  {final.name}\n', encoding="utf-8")
    note = notes.read_text(encoding="utf-8-sig").strip()
    if not note:
        note = f'MineGo UI {info["version"]} for Minecraft {info["minecraft"]} (NeoForge).'
    (destination / "notes.md").write_text(note + "\n", encoding="utf-8")
    print(f'Prepared {final.name} (SHA-256: {info["sha256"]})')
    return info


def verify(directory, tag):
    info = json.loads((directory / "manifest.json").read_text(encoding="utf-8"))
    if not TAG.fullmatch(tag) or info["tag"] != tag or info["version"] != tag[1:]:
        raise ValueError("Artifact tag does not match workflow tag")
    expected = f'minego-neoforge-{info["minecraft"]}-{info["version"]}.jar'
    if not re.fullmatch(r"[0-9]+\.[0-9]+(\.[0-9]+)?", info["minecraft"]) or info["filename"] != expected:
        raise ValueError("Unexpected artifact filename")
    jar = directory / expected
    if digest(jar) != info["sha256"] or digest(jar, "sha512") != info["sha512"]:
        raise ValueError("Artifact checksum mismatch")
    return info, jar, (directory / "notes.md").read_text(encoding="utf-8").strip()


def required(name):
    value = os.environ.get(name, "").strip()
    if not value:
        raise ValueError(f"Missing GitHub Actions setting {name}")
    return value


def configuration():
    # IDs are deliberately not inferred from project names or slugs.
    if not re.fullmatch(r"[A-Za-z0-9]{8}", required("MODRINTH_PROJECT_ID")):
        raise ValueError("MODRINTH_PROJECT_ID must be the project's 8-character ID (not slug)")
    if not re.fullmatch(r"[1-9][0-9]*", required("CURSEFORGE_PROJECT_ID")):
        raise ValueError("CURSEFORGE_PROJECT_ID must be the numeric project ID")
    required("MODRINTH_TOKEN")
    required("CURSEFORGE_TOKEN")


def request_json(url, headers, body=None):
    request = urllib.request.Request(url, data=body, headers={"User-Agent": USER_AGENT, **headers})
    try:
        with urllib.request.urlopen(request, timeout=120) as response:
            return json.load(response)
    except urllib.error.HTTPError as exc:
        # Do not print credentials, request headers, or URL query tokens.
        raise RuntimeError(f"Publishing API returned HTTP {exc.code}: {url}") from None


def upload(url, headers, metadata_field, metadata, file_field, jar):
    boundary = uuid.uuid4().hex
    data = (
        f'--{boundary}\r\nContent-Disposition: form-data; name="{metadata_field}"\r\n'
        'Content-Type: application/json\r\n\r\n'
        + json.dumps(metadata, ensure_ascii=False) + "\r\n"
        + f'--{boundary}\r\nContent-Disposition: form-data; name="{file_field}"; filename="{jar.name}"\r\n'
        'Content-Type: application/java-archive\r\n\r\n'
    ).encode("utf-8") + jar.read_bytes() + f"\r\n--{boundary}--\r\n".encode("ascii")
    return request_json(url, {**headers, "Content-Type": f"multipart/form-data; boundary={boundary}"}, data)


def publish_modrinth(directory, tag):
    info, jar, note = verify(directory, tag)
    project = required("MODRINTH_PROJECT_ID")
    if not re.fullmatch(r"[A-Za-z0-9]{8}", project):
        raise ValueError("Invalid Modrinth project ID")
    headers = {"Authorization": required("MODRINTH_TOKEN")}
    matching = [v for v in request_json(f"{MODRINTH}/project/{project}/version", headers)
                if v["version_number"] == info["version"]]
    if matching:
        if len(matching) == 1 and matching[0]["project_id"] == project and any(
            f["filename"] == jar.name and f["hashes"]["sha512"] == info["sha512"]
            for f in matching[0]["files"]
        ):
            print(f'Modrinth version already exists with identical JAR: {matching[0]["id"]}')
            return
        raise ValueError("Modrinth version already exists with different content; use a new tag")
    result = upload(f"{MODRINTH}/version", headers, "data", {
        "project_id": project,
        "name": f'MineGo UI {info["version"]}',
        "version_number": info["version"],
        "changelog": note,
        "dependencies": [],
        "game_versions": [info["minecraft"]],
        "loaders": ["neoforge"],
        "version_type": "release",
        "featured": True,
        "environment": "client_only",
        "file_parts": ["jar"],
        "primary_file": "jar",
    }, "jar", jar)
    if result["project_id"] != project or not any(
        f["filename"] == jar.name and f["hashes"]["sha512"] == info["sha512"] for f in result["files"]
    ):
        raise ValueError("Modrinth response did not match the uploaded JAR")
    print(f'Modrinth version uploaded: https://modrinth.com/mod/{project}/version/{result["id"]}')


def publish_curseforge(directory, tag):
    info, jar, note = verify(directory, tag)
    project = required("CURSEFORGE_PROJECT_ID")
    if not re.fullmatch(r"[1-9][0-9]*", project):
        raise ValueError("Invalid CurseForge project ID")
    headers = {"X-Api-Token": required("CURSEFORGE_TOKEN")}
    versions = request_json(f"{CURSEFORGE}/game/versions", headers)
    game_versions = []
    for name in (info["minecraft"], "NeoForge", "Client"):
        ids = {v["id"] for v in versions if v["name"].casefold() == name.casefold()}
        if len(ids) != 1:
            raise ValueError(f"Cannot uniquely resolve CurseForge game version: {name}")
        game_versions.append(ids.pop())
    result = upload(f"{CURSEFORGE}/projects/{project}/upload-file", headers, "metadata", {
        "displayName": f'MineGo UI {info["version"]} (NeoForge {info["minecraft"]})',
        "changelog": note,
        "changelogType": "markdown",
        "gameVersions": game_versions,
        "releaseType": "release",
        "isMarkedForManualRelease": False,
    }, "file", jar)
    if not result.get("id"):
        raise ValueError("CurseForge did not return a file ID; check author dashboard before retrying")
    print(f'CurseForge file uploaded: project {project}, file {result["id"]} (subject to approval)')


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("command", choices=["check", "configuration", "prepare", "verify", "modrinth", "curseforge"])
    parser.add_argument("--tag", default=os.environ.get("GITHUB_REF_NAME", ""))
    parser.add_argument("--directory", type=Path, default=Path("build/release"))
    parser.add_argument("--notes", type=Path, default=Path("build/release-notes.md"))
    args = parser.parse_args()
    if args.command == "configuration":
        configuration()
    elif args.command == "check":
        print(json.dumps(release_config(args.tag)))
    elif args.command == "prepare":
        prepare(args.tag, args.directory, args.notes)
    elif args.command == "verify":
        print(verify(args.directory, args.tag)[1])
    elif args.command == "modrinth":
        publish_modrinth(args.directory, args.tag)
    elif args.command == "curseforge":
        publish_curseforge(args.directory, args.tag)


if __name__ == "__main__":
    try:
        main()
    except (ValueError, RuntimeError, OSError, KeyError, zipfile.BadZipFile) as error:
        sys.exit(str(error))
