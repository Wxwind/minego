# MineGo UI 发布流程

本仓库使用 GitHub Actions 自动分发同一份正式 NeoForge JAR，不需要在开发电脑上配置发布密钥，也不需要手动向三个平台分别上传。

## 一次性配置

### 1. 创建平台项目

如果已有属于自己的 MineGo UI 项目，直接使用现有项目 ID，勿新建重复项目。首次发布使用草稿项目即可；平台要求的项目审核、描述、图标和公开状态仍由作者后台管理。

- [Modrinth](https://modrinth.com/)：登录，创建 Mod 项目。显示名称为 MineGo UI，分类选 Library，环境为 Client only，许可证 MIT，源代码链接填写 https://github.com/Wxwind/minego。已有其他无关项目占用了 `minego` slug，建议使用 `minego-ui`（创建时确认可用）。内部 Mod ID 为 `minego_ui`，不要用旧 ID。复制项目的 8 位字母数字 ID，**不是 slug**。
- [CurseForge 作者后台](https://authors.curseforge.com/#/projects/create/choose-game)：创建 Minecraft → Mods 项目，名称 MineGo UI，分类 API and Library，MIT 许可证，源代码链接同上；记录数值 Project ID。

建议的英文简介（发布时按照平台要求如实填写 [Modrinth 内容披露](https://support.modrinth.com/en/articles/16567675-content-disclosures)，包括基于 MyGo 的衍生关系和 AI 辅助内容）：

> A reactive client-side UI library for Minecraft mods. Build retained interfaces with declarative layouts, reactive state, reusable widgets, and animations. MineGo UI is a library: it does not add gameplay content or standalone menus. Install it alongside a mod that uses it. Supports Minecraft 1.21.1, NeoForge 21.1 and Java 21.

### 2. 创建 API Token

- [Modrinth Personal Access Tokens](https://modrinth.com/settings/pats)：生成发布版本所需的个人访问令牌（Version Create；如有私有草稿读取权限选项，授予必要的项目/版本读取权限）。
- [CurseForge 作者后台](https://authors.curseforge.com/)：账户 API Tokens 中生成上传令牌，参见[官方 Upload API](https://support.curseforge.com/support/solutions/articles/9000197321)。

不要发送、提交、记录 Token 明文，不要将它们写入 `gradle.properties`。

### 3. 在 GitHub 仓库配置 Variables 和 Secrets

打开 [MineGo UI Actions 设置](https://github.com/Wxwind/minego/settings/secrets/actions)。

| 位置 | 名称 | 值 |
| --- | --- | --- |
| Variables | `MODRINTH_PROJECT_ID` | Modrinth 项目的固定 ID |
| Variables | `CURSEFORGE_PROJECT_ID` | CurseForge 项目的数字 ID |
| Secrets | `MODRINTH_TOKEN` | Modrinth PAT |
| Secrets | `CURSEFORGE_TOKEN` | CurseForge 上传 Token |

Variables 标签在同一 Actions 设置页面（[直接打开](https://github.com/Wxwind/minego/settings/variables/actions)）。ID 不是密钥，Token 必须放在 Secrets 中。GitHub Release 使用工作流自带的 `GITHUB_TOKEN`，无需第三个令牌；仅 GitHub Release job 授予 `contents: write` 权限。

## 发布新版本

1. 在 `gradle.properties` 设置 `mod_version`（例如 `0.1.0`）。
2. 完成测试、更新需要同步的文档版本，并提交代码（包括发布 workflow 和脚本）。
3. 推送正常提交后创建并推送相同版本的注释 tag。下面以 PowerShell 为例：

```powershell
git push origin HEAD
git tag -a v0.1.0 -m "Initial MineGo UI release"
git push origin v0.1.0
```

只支持稳定版本格式 `vX.Y.Z`。注释 tag 内容是三平台使用的发布说明（可填写多行 changelog）。普通 push 或 pull request 仅构建，不发布。

`Publish release` workflow 会检查 tag 与 `mod_version` 匹配、四项配置齐全，执行发布脚本测试与 Gradle build（包括正式 JAR 检查），按 JAR 元数据复核 Minecraft/NeoForge/Mod 版本。它将正式 JAR 和 SHA-256/SHA-512 校验数据作为 Actions Artifact，三个独立发布 job 下载同一构建产物：

- GitHub Release：JAR 与 SHA256SUMS。
- Modrinth：NeoForge、Minecraft 1.21.1、Client only、Release，使用项目 ID。
- CurseForge：动态查询官方游戏版本 ID，标记 NeoForge、Minecraft 1.21.1、Client、Release。

从 [Actions](https://github.com/Wxwind/minego/actions) 查看三个 job 的结果；GitHub 下载在 [Releases](https://github.com/Wxwind/minego/releases)。首个版本上传后，Modrinth 草稿需要作者提交审核，CurseForge 文件可能需要审核；成功上传并不代表立即公开。

## 本地验证（不发布）

```powershell
python -B -m unittest discover -s .github/scripts
.\gradlew.bat --offline build
python -B .github/scripts/release.py check --tag v0.1.0
Set-Content -Encoding utf8 build/release-notes.md "Local verification"
python -B .github/scripts/release.py prepare --tag v0.1.0
python -B .github/scripts/release.py verify --tag v0.1.0
```

上述步骤不会访问发布 API。不要为了测试 workflow 创建并推送一个真实版本 tag。

## 发布失败怎么办

如配置缺失或版本不符，所有上传都会停止。三个发布 job 独立运行；如果某个平台失败，先检查它的作者后台是否已经收到该文件，然后只重跑失败的 job（Re-run failed jobs），不要重新打 tag 或重跑已经成功的平台。GitHub 和 Modrinth 会检查已有版本的文件是否与当前产物完全相同；不会覆盖不同内容的已有版本。CurseForge 上传 API 不提供可靠的幂等键，若网络中断且后台已经收到文件，不要盲目重传。已发布的版本不要移动或强制覆盖 tag；修复后使用新版本。

接口参考：[Modrinth Create Version API](https://docs.modrinth.com/api/operations/createversion/)、[CurseForge Upload API](https://support.curseforge.com/support/solutions/articles/9000197321)、[GitHub Actions Secrets](https://docs.github.com/en/actions/how-tos/write-workflows/choose-what-workflows-do/use-secrets)。
