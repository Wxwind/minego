# 安装与接入

本指南对应 MineGo UI 0.1.0、Minecraft 1.21.1、NeoForge 21.1.250 和 Java 21。

:::info 发布状态
MineGo UI 计划通过 Modrinth 或其他 Mod 平台分发。正式下载地址和平台 ID 待发布后补充。现在可以使用本地构建的 JAR 或下方的源码联调方式。
:::

## 玩家安装

1. 在需要 MineGo UI 的 Mod 的依赖列表中找到 MineGo UI，选择与游戏版本、加载器和该 Mod 要求匹配的文件。
2. 使用启动器安装时，检查实例的 Mod 列表是否已经包含 MineGo UI。手动安装时，将 MineGo UI 和使用它的 Mod 的 JAR 放入同一个客户端实例的 `mods` 文件夹，每个 Mod 只保留一个版本。
3. 重新启动游戏，在 Mods 列表里确认 MineGo UI 已加载。由依赖它的 Mod 提供菜单或快捷键，单独安装框架不会添加示例入口。

如果只想玩游戏，到这里就可以了。以下步骤供开发者使用。

## 开发者选择依赖来源

以下采用 NeoForge ModDevGradle 和 Groovy DSL。**三种来源选一种**，然后声明客户端依赖。

### Modrinth Maven（发布后）

在 MineGo UI 的 Modrinth 项目页复制项目 ID，再从对应的 NeoForge 文件版本页复制版本 ID。将下面两个占位符替换后合并到 `build.gradle`。

```groovy
repositories {
    maven {
        url = uri("https://api.modrinth.com/maven")
        content { includeGroup "maven.modrinth" }
    }
}

dependencies {
    implementation "maven.modrinth:PROJECT_ID:VERSION_ID"
}
```

平台 ID 和 Mod 内部的 `modId` 用途不同。固定版本 ID 可以选中具体的发布文件。详细规则见 [Modrinth Maven 指南](https://support.modrinth.com/en/articles/8801191-modrinth-maven)。

### 从其他平台下载 JAR

将下载的正式 JAR 放到开发项目的 `libs/`，在 `build.gradle` 中按实际文件名填写路径。下面以本地构建的文件名为例。

```groovy
dependencies {
    implementation files("libs/minego-neoforge-1.21.1-0.1.0.jar")
}
```

发布前可在 MineGo UI 仓库根目录运行 `.\gradlew.bat build`，从 `build/libs/` 取出这个文件。开发时如果已通过 Gradle 加载，就不要再往 `run/mods/` 复制同一份。

### 源码联调

需要修改框架时，把 [MineGo UI 仓库](https://github.com/Wxwind/minego) 放在你的 Mod 工程旁边。在你的 `settings.gradle` 末尾加入：

```groovy
includeBuild(file(providers.gradleProperty("minegoDir").getOrElse("../minego")))
```

在你的 `build.gradle` 中加入：

```groovy
dependencies {
    implementation "top.wxwind:minego-neoforge-1.21.1:0.1.0"
}
```

Gradle 按组名和工程名将依赖替换为本地工程。需要其他路径时在 `gradle.properties` 设置 `minegoDir=D:/projects/minego`。该坐标用于组合构建，和 Modrinth Maven 坐标分开使用。

## 声明客户端依赖

如果你的 Mod 必须使用 MineGo UI 显示界面，在 `META-INF/neoforge.mods.toml` 中追加下列内容。使用模板的项目请改 `src/main/templates` 下的源文件。把 `examplemod` 换成你的 Mod ID。

```toml
[[dependencies.examplemod]]
modId="minego_ui"
type="required"
versionRange="[0.1.0]"
ordering="NONE"
side="CLIENT"
```

这里精确匹配当前版本。升级时根据实际测试结果调整版本范围，使用 JAR 内声明的 Mod 版本。`side="CLIENT"` 只控制依赖检查，仍需把界面类和事件注册限制在客户端。

刷新 Gradle，运行 `.\gradlew.bat compileJava`。接着按[快速开始](./getting-started.md)验证客户端能打开界面。发布自己的 Mod 时，在分发平台标注 MineGo UI 为客户端前置，让用户单独安装，避免将框架类重复打包。
