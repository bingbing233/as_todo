# Android Studio 待办清单

用 Kotlin 编写的 Android Studio 插件。待办列表保存在当前项目的本地工作区设置中，重新打开项目时会恢复顺序和完成状态。

## 使用

1. 打开 IDE 右侧的 **Todo List** 工具窗口，也可以通过 **View → Tool Windows → Todo List** 打开。
2. 输入待办内容，按回车或点 **新增**。新待办排在末尾。
3. 勾选或取消勾选标题左侧的复选框来切换完成状态。顶部显示项目中未完成的待办数。
4. 双击标题可直接编辑，按回车保存，按 Esc 取消。标题显示不全时，将鼠标悬停在标题上可查看全文。
5. 用顶部的下拉菜单切换 **全部**、**未完成** 或 **已完成**。在 **全部** 视图中选中一项，可用底部工具栏上移或下移。三个视图都支持选中后删除。
6. 在编辑器选中代码或注释，右键选择 **创建待办**。选中文字会作为标题，多行会合并成一行。在清单中选中该项，点底部的 **跳转到来源** 图标可回到创建时记录的位置。

侧边栏的 **Todo List** 图标显示当前项目的未完成数量。1–9 项显示对应数字，10 项及以上显示 `9+`，0 项时隐藏角标。悬停在图标上可查看实际数量。

插件界面跟随 Android Studio 当前的界面语言，支持简体中文和英文，其他语言使用英文。

## 构建和安装

插件面向 Android Studio 2026.2（IDE 构建号 `262.*`）。需要 JDK 25，macOS 可以使用 Android Studio 自带的 JetBrains Runtime。

在本目录运行以下命令生成安装包。

```sh
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew buildPlugin
```

如果 Android Studio 装在其他位置，将 `JAVA_HOME` 指向对应的 JDK 25，并传入 `-PandroidStudioPath="/path/to/Android Studio.app"`。Windows 使用 `gradlew.bat`，并将 `androidStudioPath` 指向 Android Studio 安装目录。

打包后，在 **Settings → Plugins → ⚙ → Install Plugin from Disk…** 中选择 `build/distributions/android-studio-todo-1.0.3.zip`，按 IDE 提示重新加载或重启。
