# 咖咖啡 KaCoffee (v2.0 · Android Native)

> **工作日 2 秒防失眠，周末记下好风味。**  
> 一款融合 **复古胡桃木咖啡馆氛围 × 实时咖啡因代谢曲线 × 小红书风活页拼贴手账 × 小幸运月度账单** 的原生咖啡记录应用。

### 界面截图预览

| qa00 | qa01 | qa02 | qa03 | qa05 |
| :---: | :---: | :---: | :---: | :---: |
| <img width="200" alt="qa00" src="https://github.com/user-attachments/assets/0ae59257-f071-4f3a-91e8-671b535dec54" /> | <img width="200" alt="qa01" src="https://github.com/user-attachments/assets/b04a0fa8-5155-4122-bd98-1b231eb4d6a9" /> | <img width="200" alt="qa02" src="https://github.com/user-attachments/assets/858ee806-5ce3-4d80-a308-e3af0ece1c0c" /> | <img width="200" alt="qa03" src="https://github.com/user-attachments/assets/1eb1b57d-b858-4727-97c2-4f695176cd6e" /> | <img width="200" alt="qa05" src="https://github.com/user-attachments/assets/ec0c6196-f8e6-4cdd-a3a4-5c17f7456c38" /> |

| qa06 | qa07 | qa09 | qa11 | qa12 |
| :---: | :---: | :---: | :---: | :---: |
| <img width="200" alt="qa06" src="https://github.com/user-attachments/assets/4f55beae-9831-474f-8b8c-296bbfdea93c" /> | <img width="200" alt="qa07" src="https://github.com/user-attachments/assets/0f197c8f-9da7-4a1d-ab54-850ccfb655bc" /> | <img width="200" alt="qa09" src="https://github.com/user-attachments/assets/df200e0c-c245-4063-ae16-aa93f97ca95b" /> | <img width="200" alt="qa11" src="https://github.com/user-attachments/assets/44e9bff4-3272-4ea6-884b-f68a5ead061d" /> | <img width="200" alt="qa12" src="https://github.com/user-attachments/assets/dce7079d-3453-4c6f-aa8c-f87054d9ecb3" /> |

## 核心功能一览
- **极速记录 & 实时防失眠监测（首页）**
  - 咧嘴笑小咖豆动态主卡：展示今日摄入总 `mg`、杯数、每日上限进度条、当前体内剩余咖啡因及睡前预计残留；
  - **随手拍杯贴 OCR 识别**：主界面一键直达系统相机，内置离线中文 OCR，自动过滤取餐号/时间/甜度冰量噪声，智能识别品牌（瑞幸/星巴克/古茗/霸王茶姬/Manner/库迪等）、饮品名、杯型与店铺并匹配本地饮品库；
  - **6 格一键速记**：支持点击 1 秒记录、长按编辑替换（从内置饮品库选择或自定义），并实时同步至桌面小组件；
  - **今日记录**：iOS 风格左滑弹出删除按钮、点击进入二级菜单微调饮用量/实付金额/饮用时间或一键转为手账；
  - **24 小时咖啡因衰减曲线**：带横纵坐标轴、时间标尺、半衰期衰减预测、当前时间发光点与个人睡前安全参考线。
- **活页拼贴咖啡手账（手账）**
  - 奶油棉纸方格活页设计，搭配金属活页环、复古长尾夹 / 莫兰迪和纸胶带、热敏杯贴编号贴纸（`No.00X`）、微倾拍立得照片（带角胶带）、莫兰迪风味标签与 9×8 像素红心评分；
  - 添加照片自动读取 EXIF 拍摄时间并离线 OCR 自动预填品牌/饮品/店铺/城市；
  - 支持「是否同步计入今日咖啡因饮用记录」开关（纯随笔手账不污染今日摄入统计）；
  - 一键生成 **1080×1380 拍立得手账分享长图** 并调用系统分享。
- **小幸运咖啡账单（洞察）**
  - 月度咖啡人格头卡 + 复古双圆缺口咖啡票根（本月杯数、快乐基金支出、累计咖啡因、近 7 日日均）；
  - 近 7 天续命节拍渐变柱状图 + 本月最偏爱 Top 3 风味榜；
  - 一键生成 **1080×1380 热敏月度续命小票**（含「小幸运 PASS」印章与 Code-128 条形码）。
- **复古咖啡师个人档案（我的）**
  - 可自定义每日咖啡因上限、可视化睡前时间选择器、代谢半衰期与睡前安全线；
  - 支持本地完整 JSON 数据导出与去重合并导入（Android / iOS 跨端备份格式通用）。
- **4×2 桌面小组件（Jetpack Glance）**
  - 大字实时显示今日 `mg` 与杯数，底部单排布局（横向药丸拍照键直达无界面 `QuickOcrActivity` 拍照识别，不拉起主 App + 6 个同步的快捷常喝按钮），点击后通过 Room 响应式流即时刷新。

## 技术栈
- **语言 / UI**：Kotlin + Jetpack Compose (Material 3)
- **持久化**：Room (SQLite v4，含完整 `MIGRATION_2_3`、`MIGRATION_3_4`) + SharedPreferences
- **桌面小组件**：Jetpack Glance AppWidget
- **离线识别**：Google ML Kit Chinese Text Recognition (`text-recognition-chinese`)
- **序列化 / 测试**：Kotlinx Serialization + JUnit 4（核心代谢算法、OCR 解析、手账备份与人格文案均含单元测试）

## 目录结构
```text
KaCoffee_Android_v2/
├── app/src/main/
│   ├── assets/drinks_preset.json         # 内置饮品咖啡因数据库（可直接复用到 iOS）
│   ├── res/
│   │   ├── drawable/                     # 小咖豆吉祥物、6 枚经典手绘饮品 PNG、相机图标
│   │   ├── drawable-nodpi/               # 胡桃木桌面底图、爱迪生暖灯吧台头图
│   │   └── mipmap-xxhdpi/ic_launcher.png # 应用桌面图标
│   └── java/com/kacoffee/app/
│       ├── MainActivity.kt               # 主入口、顶栏、悬浮胡桃木底栏、相机直拍
│       ├── QuickOcrActivity.kt           # 桌面小组件专用无界面直拍 OCR Activity
│       ├── data/                         # Room Entity/DAO/DB、照片存储、用户偏好与 6 格常喝
│       ├── domain/                       # 咖啡因半衰期计算、OCR 解析、EXIF、备份、1080×1380 分享图渲染
│       ├── ui/
│       │   ├── KaCoffeeViewModel.kt      # 全局状态与业务逻辑
│       │   ├── theme/Theme.kt            # 复古胡桃木 + 仿古黄铜色板
│       │   ├── components/               # 饮品图标、像素红心、左滑删除、木纹/活页/票根装饰
│       │   └── screens/                  # 首页、手账、洞察、设置、选饮品与详情编辑弹窗
│       └── widget/KaCoffeeWidget.kt      # 4×2 响应式桌面小组件
├── app/src/test/java/com/kacoffee/app/   # 单元测试
└── docs/IOS_PORTING_GUIDE.md             # iOS (SwiftUI) 跨平台移植开发交接文档
```

## 快速构建与运行（Android）
1. 使用 **Android Studio**（建议 Ladybug / Meerkat 及以上，内置 JDK 17）打开本项目根目录。
2. 首次打开等待 Gradle 自动同步依赖（`compileSdk = 35`，`minSdk = 26`）。
3. 命令行运行测试与打包 Debug APK：
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```
   输出的 APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。
