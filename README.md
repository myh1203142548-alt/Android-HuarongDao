# 三国华容道 · HuarongDao

一款原生 Android 纯离线单机华容道应用，使用 Kotlin + Jetpack Compose 构建，未申请 `INTERNET` 等网络权限。内置 24 关精选经典阵型、离线最优解求解引擎、合成木块与五声古音、双主题切换，以及支持卸载重装与跨手机迁移的对战数据备份功能。

**[下载 Android 安装包（APK，约 19.8 MB）](https://github.com/myh1203142548-alt/Android-HuarongDao/releases/download/v1.0.0/HuarongDao-1.0.0.apk)**

支持 Android 7.0 及以上设备，无需登录 GitHub 即可下载。

## 功能

### 24 关精选经典阵型
所有关卡均经求解器验证可解、布局互异、难度严格递增，按四个阶梯划分：

| 难度阶梯 | 关卡范围 | 最优步数 | 代表阵型 |
| --- | --- | --- | --- |
| 初窥门径 | 第 1–6 关 | 9–39 步 | 初出茅庐、比翼横空、捷足先登、近在咫尺 |
| 小试牛刀 | 第 7–12 关 | 40–60 步 | 雨声淅沥、左右布兵、兵临城下、齐头并进 |
| 运筹帷幄 | 第 13–18 关 | 62–77 步 | 将拥曹营、桃花园中、守口如瓶、过关斩将 |
| 登峰造极 | 第 19–24 关 | 81–103 步 | 横刀立马（81 步）、插翅难飞、水泄不通、小燕归巢 |

### 操控与经典计步
- **顺滑跟手滑动**：单次连续拖动即可直滑两格或小卒 L 形拐弯
- **点击快捷移动**：轻点棋子，单方向自动滑行；多方向高亮可选目标格
- **经典计步规则**：同一枚棋子连续移动记为 1 步，退回本步起点自动消步
- 悔棋、重置确认、断局自动保存与恢复（选关页提供微缩棋盘预览）
- `AudioTrack` 离线实时合成木块推滑、悔棋轻敲、玉磬提示与五声音阶通关音效
- 支持**古宣昼**、**沉香夜**与**跟随系统**三种主题切换

### 离线智能提示与自动演示
- 点击「提示」高亮推荐棋子、绘制金色箭头与虚线落点，并显示剩余最优步数
- 支持「代走一步」辅助或「演示」全程动画通关（自动演示通关计 1 星，不影响个人最佳纪录）

### 战绩归档与跨设备迁移
- **战绩与生涯总览**：自动统计已破关卡、累计星数、通关局数、完美最优解次数、累计步数与总用时，并保留最近 200 条通关战绩
- **Android 系统自动备份**：已配置 `backup_rules.xml` 与 `data_extraction_rules.xml`（覆盖 `huarongdao_prefs.xml`），支持系统云备份与换机助手自动迁移
- **本地存档文件（卸载不丢失）**：基于 Android SAF 导出 `.json` 存档文件至手机公共目录，首次导出后自动绑定持久化写入权限并支持通关自动同步更新（可随时解绑）
- **跨手机离线存档码**：一键生成 `HRD1:...` 压缩校验存档码（GZIP + 纯 Kotlin Base64Url + SHA-256 16 位防篡改校验），粘贴即可一键恢复
- **导入前预览与智能合并**：导入前展示关卡数、星数、战绩条数与未完棋局摘要，支持**智能合并**（保留更优成绩与去重战绩，幂等不重复累加）或**完全覆盖本地**

## 求解引擎

自研离线求解器位于 [`app/src/main/java/com/huarongdao/app/engine/`](app/src/main/java/com/huarongdao/app/engine/)：

- 60 位规范状态编码（`Long`，每格 3 位，无对象装箱）与原始数组开放寻址哈希集合
- 优先执行精确广度优先搜索（BFS），保证全部 24 关及常规残局返回数学最优步数
- 当稀疏入门局因玩家偏离最优路径超出 `maxStates` 时，自动切换为 Weighted A*（启发式综合曹操曼哈顿距离与出口阻挡子力）兜底求解

## 技术栈

| 项 | 版本 |
| --- | --- |
| Kotlin | 2.0.21 |
| Jetpack Compose | BOM 2025.03.01（Material 3） |
| Android Gradle Plugin | 8.7.3 |
| Gradle | 8.11.1 |
| Gson | 2.10.1 |
| JDK | 17 |
| minSdk / targetSdk | 24 (Android 7.0) / 35 (Android 15) |

架构上采用单 Activity + Compose 手写路由，状态集中在 `GameViewModel`，模型层与引擎层为纯 Kotlin 实现（无 `android.*` 依赖），可直接运行 JVM 单元测试。

## 构建

需要 Android SDK（compileSdk 35）与 JDK 17。

```bash
# 指定 SDK 路径：写入 local.properties 的 sdk.dir，或设置 ANDROID_HOME 环境变量
./gradlew assembleDebug      # 产物：app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease    # 未配置签名，产物为未签名包
./gradlew test               # 运行单元测试
```

单元测试覆盖棋盘规则与计步逻辑、全部 24 关求解与回放验证（含「横刀立马」81 步及稀疏局兜底求解）、以及备份编解码与智能合并幂等性。

## 安装

点击 [下载华容道.apk](https://github.com/myh1203142548-alt/Android-HuarongDao/releases/download/v1.0.0/HuarongDao-1.0.0.apk)，支持 Android 7.0 及以上设备离线安装运行，下载过程无需登录 GitHub。也可以前往 [v1.0.0 Release 发布页](https://github.com/myh1203142548-alt/Android-HuarongDao/releases/tag/v1.0.0) 下载。

## 目录结构

```
app/src/main/java/com/huarongdao/app/
├── model/    棋子、关卡定义、24 关经典阵型与战绩/备份数据模型
├── engine/   棋盘规则引擎、计步合并与 BFS + Weighted A* 求解器
├── data/     本地持久化存储、SAF 文件读写与存档编解码/智能合并
├── audio/    离线 PCM 合成音效引擎
└── ui/       Compose 界面、木质棋盘手势渲染、弹窗与主题
```
