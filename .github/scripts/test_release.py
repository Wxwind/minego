from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
import zipfile

import release


class ReleaseTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)
        self.props = self.root / "gradle.properties"
        self.props.write_text("mod_version=0.1.0\nminecraft_version=1.21.1\nmod_id=minego_ui\n")
        self.libs = self.root / "libs"
        self.libs.mkdir()
        self.jar = self.libs / "minego-neoforge-1.21.1-0.1.0.jar"
        with zipfile.ZipFile(self.jar, "w") as jar:
            jar.writestr("META-INF/neoforge.mods.toml", """
[[mods]]
modId="minego_ui"
version="0.1.0"
displayName="MineGo UI"
[[dependencies.minego_ui]]
modId="minecraft"
versionRange="[1.21.1]"
[[dependencies.minego_ui]]
modId="neoforge"
type="required"
""")
        self.notes = self.root / "notes.md"
        self.notes.write_text("Release notes")
        self.dest = self.root / "release"

    def stage(self):
        return release.prepare("v0.1.0", self.dest, self.notes, self.props, self.libs)

    def test_version_tag(self):
        self.assertEqual(release.release_config("v0.1.0", self.props)["version"], "0.1.0")
        for invalid in ["0.1.0", "v0.1.1", "v01.1.0", "v0.1.0-beta", "v0.1.0;echo"]:
            with self.subTest(invalid=invalid), self.assertRaises(ValueError):
                release.release_config(invalid, self.props)

    def test_exact_jar_and_hash(self):
        info = self.stage()
        version, jar, notes = release.verify(self.dest, "v0.1.0")
        self.assertEqual(info, version)
        self.assertEqual(jar.read_bytes(), self.jar.read_bytes())
        self.assertEqual(notes, "Release notes")
        jar.write_bytes(b"tampered")
        with self.assertRaisesRegex(ValueError, "checksum"):
            release.verify(self.dest, "v0.1.0")

    def test_reject_test_code(self):
        with zipfile.ZipFile(self.jar, "a") as jar:
            jar.writestr("top/wxwind/minego/testing/UiTester.class", b"test")
        with self.assertRaisesRegex(ValueError, "Test code"):
            self.stage()

    def test_reject_wrong_embedded_version(self):
        with zipfile.ZipFile(self.jar, "w") as jar:
            jar.writestr("META-INF/neoforge.mods.toml", '[[mods]]\nmodId="minego_ui"\nversion="0.2.0"\ndisplayName="MineGo UI"\n')
        with self.assertRaisesRegex(ValueError, "metadata"):
            self.stage()

    def test_requires_all_settings(self):
        with patch.dict("os.environ", {}, clear=True), self.assertRaisesRegex(ValueError, "MODRINTH_PROJECT_ID"):
            release.configuration()
        with patch.dict("os.environ", {
            "MODRINTH_PROJECT_ID": "AbCd1234", "CURSEFORGE_PROJECT_ID": "12345",
            "MODRINTH_TOKEN": "fake", "CURSEFORGE_TOKEN": "fake"
        }, clear=True):
            release.configuration()

    def test_modrinth_publish_and_idempotency(self):
        info = self.stage()
        result = {"id": "version1", "project_id": "AbCd1234", "version_number": "0.1.0",
                  "files": [{"filename": self.jar.name, "hashes": {"sha512": info["sha512"]}}]}
        with patch.dict("os.environ", {"MODRINTH_PROJECT_ID": "AbCd1234", "MODRINTH_TOKEN": "fake"}), \
             patch.object(release, "request_json", return_value=[]), \
             patch.object(release, "upload", return_value=result) as upload:
            release.publish_modrinth(self.dest, "v0.1.0")
            args = upload.call_args.args
            self.assertEqual(args[2], "data")
            self.assertEqual(args[3]["loaders"], ["neoforge"])
            self.assertEqual(args[3]["game_versions"], ["1.21.1"])
            self.assertEqual(args[3]["environment"], "client_only")
            self.assertEqual(args[-1].read_bytes(), self.jar.read_bytes())
        with patch.dict("os.environ", {"MODRINTH_PROJECT_ID": "AbCd1234", "MODRINTH_TOKEN": "fake"}), \
             patch.object(release, "request_json", return_value=[result]), \
             patch.object(release, "upload") as upload:
            release.publish_modrinth(self.dest, "v0.1.0")
            upload.assert_not_called()

    def test_curseforge_publish_metadata(self):
        self.stage()
        versions = [{"name": "1.21.1", "id": 10}, {"name": "NeoForge", "id": 20},
                    {"name": "Client", "id": 30}, {"name": "Forge", "id": 40}]
        with patch.dict("os.environ", {"CURSEFORGE_PROJECT_ID": "12345", "CURSEFORGE_TOKEN": "fake"}), \
             patch.object(release, "request_json", return_value=versions), \
             patch.object(release, "upload", return_value={"id": 123}) as upload:
            release.publish_curseforge(self.dest, "v0.1.0")
            args = upload.call_args.args
            self.assertTrue(args[0].endswith("/projects/12345/upload-file"))
            self.assertEqual(args[2], "metadata")
            self.assertEqual(args[3]["gameVersions"], [10, 20, 30])
            self.assertEqual(args[3]["releaseType"], "release")
            self.assertEqual(args[-1].read_bytes(), self.jar.read_bytes())

    def test_multipart_fields(self):
        with patch.object(release, "request_json", return_value={}) as request:
            release.upload("https://example.invalid", {}, "data", {"name": "MineGo UI"}, "jar", self.jar)
            _, headers, body = request.call_args.args
            self.assertIn("multipart/form-data; boundary=", headers["Content-Type"])
            self.assertIn(b'name="data"', body)
            self.assertIn(b'name="jar"; filename="minego-neoforge-1.21.1-0.1.0.jar"', body)
            self.assertIn(self.jar.read_bytes(), body)


if __name__ == "__main__":
    unittest.main()
