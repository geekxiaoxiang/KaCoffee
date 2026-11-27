# 咖咖啡 KaCoffee · iOS (SwiftUI) 移植开发交接文档

本文档面向负责将 **KaCoffee Android v2** 移植为 **iOS 原生版本** 的同事，完整梳理了架构映射、可直接复用的静态资源、数据模型、核心算法、视觉设计规范与跨端 JSON 备份协议。

---

## 1. 推荐 iOS 技术栈与模块映射

| 功能模块 | Android 源码路径 | 推荐 iOS 实现方案（iOS 17+） |
| :--- | :--- | :--- |
| UI 框架 | Jetpack Compose M3 (`ui/screens/*`) | **SwiftUI** |
| 本地数据库 | Room v4 (`data/AppDatabase.kt`, `IntakeEntity.kt`) | **SwiftData (`@Model`)** 或 GRDB/SQLite |
| 偏好与 6 格常喝 | `data/UserPrefs.kt` (SharedPreferences) | **App Group `UserDefaults`**（主 App 与 Widget 共享） |
| 离线杯贴 OCR | ML Kit Chinese (`domain/CupLabelOcrRecognizer.kt`) | **Apple Vision `VNRecognizeTextRequest`**（`recognitionLanguages = ["zh-Hans", "en-US"]`，零第三方依赖且纯离线） |
| 杯贴文本解析 | `domain/OcrLabelParser.kt` | 纯逻辑直译 Swift（含取餐号/时间/冰度去噪与品牌/杯型匹配） |
| 咖啡因代谢模型 | `domain/CaffeineCalculator.kt` | 纯数学函数直译 Swift，直接对照 `CaffeineCalculatorTest.kt` 编写 XCTest |
| 照片 EXIF 时间 | `domain/PhotoMetadataHelper.kt` | `ImageIO` (`CGImageSourceCopyPropertiesAtIndex` -> `kCGImagePropertyExifDateTimeOriginal`) |
| 桌面小组件 | Jetpack Glance (`widget/KaCoffeeWidget.kt`) | **WidgetKit**（`.systemMedium` 4×2 + iOS 17 `AppIntent` 交互按钮实现 6 格一键速记 + URL Scheme `kacoffee://ocr` 直拍） |
| 分享长图生成 | `domain/ShareCardRenderer.kt` (`1080×1380` Canvas) | SwiftUI **`ImageRenderer`**（`scale = 1.0`, `1080×1380`）+ `ShareLink` / `UIActivityViewController` |
| 备份导出/导入 | `domain/BackupManager.kt` + SAF | `.fileExporter` / `.fileImporter`（`.json`），保持 JSON Schema 完全兼容 |

---

## 2. 可直接复用的资源文件（零重画，直接拖入 Xcode）

1. **内置饮品数据库（100% 通用 JSON）**
   - `app/src/main/assets/drinks_preset.json`
   - 包含瑞幸、星巴克、霸王茶姬、古茗、Manner、库迪、手冲及红牛等常见饮品咖啡因含量、参考价、默认杯量与加浓缩增量。
2. **图片与贴图资产（直接导入 `Assets.xcassets`）**
   - 应用图标：`app/src/main/res/mipmap-xxhdpi/ic_launcher.png`
   - 小咖豆吉祥物（透明 PNG）：`app/src/main/res/drawable/ic_bean_mascot.png`（首页带缓慢上下漂浮 + 轻微左右摇摆呼吸动画）
   - 6 枚经典手绘饮品图标（256×256 透明 PNG）：
     - `ic_drink_americano.png`（美式）
     - `ic_drink_latte.png`（拿铁 / 生椰拿铁）
     - `ic_drink_tea.png`（轻乳茶 / 茶饮）
     - `ic_drink_coldbrew.png`（冷萃）
     - `ic_drink_pourover.png`（手冲）
     - `ic_drink_energy.png`（红牛 / 能量饮品）
   - 复古胡桃木全局背景：`app/src/main/res/drawable-nodpi/bg_walnut_wood.jpg`
   - 爱迪生暖光吧台头图：`app/src/main/res/drawable-nodpi/bg_cafe_bar_hero.jpg`
   - 拍照按钮深色图标：`app/src/main/res/drawable/ic_camera_dark.png`

---

## 3. 核心数据模型（Room v4 Schema 对照）

### 3.1 `IntakeEntity`（单条饮用 / 手账记录）
```swift
struct IntakeRecord: Codable, Identifiable {
    var id: Int64               // 主键自增
    var drinkId: String         // 预设饮品 ID，或 "custom" / "journal"
    var displayName: String     // 展示名，如 "生椰拿铁"、"瑰夏手冲"
    var brand: String           // 品牌，如 "瑞幸咖啡"、"古茗"、"独立咖啡馆"
    var shopName: String        // 店铺名（选填），如 "安福路店"
    var kind: String            // "americano" | "latte" | "tea" | "coldbrew" | "pourover" | "energy"
    var caffeineMg: Float       // 实际咖啡因摄入量 (mg)
    var price: Double           // 实付金额 (¥)
    var timestampMillis: Int64  // 饮用/记录时间（毫秒时间戳，用户可手动改日期与时间）
    var isJournal: Bool         // 是否展示在「手账」列表
    var countInIntake: Bool     // 是否计入「今日摄入统计/衰减曲线/桌面小组件」
                                // 注意：从手账页新建时默认 false，由用户勾选决定！
    var city: String            // 城市邮戳，如 "上海"
    var rating: Int             // 喜爱评分 0..5（UI 为 9×8 像素红色爱心）
    var tagsCsv: String         // 逗号分隔的风味印象标签，如 "花香清透,回购必点"
    var note: String            // 手账笔记 / 心情语录
    var photoPath: String       // 沙盒内压缩照片相对/绝对路径
}
```

### 3.2 `UserSettings`（用户代谢与睡前参数）
- `dailyLimitMg: Int = 400`（范围 `100..600`，步进 `25`，快捷档位 `200` / `400`）
- `halfLifeHours: Double = 5.0`（范围 `3.0..8.0`，步进 `0.5`）
- `bedtimeHour: Int = 23`, `bedtimeMinute: Int = 0`
- `bedtimeSafeThresholdMg: Int = 50`（范围 `20..100`，步进 `10`）

### 3.3 `QuickSlotDrink`（6 格一键速记）
- 持久化长度固定为 6 的数组，每个槽位含：`id`, `shortName`, `brand`, `kind`, `caffeineMg`, `price`。
- 首页长按任意槽位可从 `drinks_preset.json` 替换或自定义，保存后必须立即通知 WidgetKit `WidgetCenter.shared.reloadAllTimelines()`。

---

## 4. 核心算法规范（请与 Android 保持完全一致）

参考源码：`app/src/main/java/com/kacoffee/app/domain/CaffeineCalculator.kt` 与 `CaffeineCalculatorTest.kt`。

1. **单杯体内剩余咖啡因（指数半衰期衰减）**：
   - 若 `targetTime < intakeTime`，返回 `0`；
   - 否则 `elapsedHours = (targetTime - intakeTime) / 3_600_000.0`；
   - `remaining = caffeineMg * pow(0.5, elapsedHours / halfLifeHours)`。
2. **24 小时衰减曲线**：
   - 时间窗口为当日 `06:00` 到次日 `06:00`（共 24 小时），每 30 分钟采样一个点（49 个点）；
   - 需汇总前一日至今日内所有 `countInIntake == true` 的记录在每个采样点的残留叠加值；
   - 图表含 Y 轴（0 / 中值 / 向上取整至 100 的最大值）、X 轴时间标尺（`06:00`, `12:00`, `18:00`, `00:00`, `06:00`）、绿色虚线睡前安全线、红色虚线睡前时间线与当前时刻发光点。
3. **建议截止喝咖啡时间（`cutoffLabel`）**：
   - 假设最后一杯单杯摄入 `sampleDoseMg = 150.0` mg，使其在 `bedtime` 时残留不超过 `safeThresholdMg`：
   - `hoursBeforeBed = halfLifeHours * log2(sampleDoseMg / safeThresholdMg)`，从 `bedtime` 倒推即得建议截止时刻（默认 23:00 睡、5h 半衰期、50mg 阈值约在 `15:04` / 按实际计算展示）。
4. **杯贴 OCR 解析规则（`OcrLabelParser.kt`）**：
   - 先过滤取餐号/订单编号（如 `A028`、`#12`、`NO.112`、`取餐码`）、日期时间、电话与冰度/糖度修饰词；
   - 优先识别品牌关键词（瑞幸、星巴克、库迪、Manner、古茗、霸王茶姬、喜茶、蜜雪、茶百道、Peet's、Seesaw、Tim Hortons 等）与杯型倍率（小杯 `0.85`、标准/中杯 `1.0`、大杯 `1.15`、超大杯 `1.3`）；
   - 匹配 `drinks_preset.json` 中最相近饮品，若无精确命中则按品类名关键词推断 `kind` 与估算 `mg`。
5. **月度咖啡人格档位（`ShareCardRenderer.monthlyPersona`）**：
   - `0 杯`：`佛系养生观察员`
   - `≤ 8 杯且 < 1200mg`：`轻盈赏味生活家`
   - `≤ 22 杯且 < 3600mg`：`优雅续命控糖派`
   - `≤ 40 杯`：`硬核打工续命官`
   - `> 40 杯`：`深烘咖啡因战神`

---

## 5. 视觉与交互设计规范（Aesthetic v4 定稿）

### 5.1 配色 Token（对照 `ui/theme/Theme.kt` & `AestheticDecor.kt`）
- **复古胡桃木暗底系**：
  - `BgRoast`: `#140D09`
  - `CardRoast`（半透明漆面胡桃木卡）: `#DF261912`（实色弹窗底：`#261912`）
  - `CardSoft`: `#38261B`
  - `BorderWarm`: `#634834`
  - `BrassGold`（仿古黄铜细边与小标题）: `#D8A158`
  - `HoneyGold`（暖琥珀主强调色）: `#FFBC57`，渐变尾色 `HoneyDeep`: `#DF8B2E`
  - `CreamText`: `#FFF8EE`，`LatteMuted`: `#D2BFA9`
  - `SageGreen`（安全安眠）: `#83DC9F`，`CoralRed`（超标/删除）: `#FF6D5E`
- **手账奶油棉纸 & 票根系**：
  - `PaperCream`: `#FCF6EA` -> `PaperCreamDeep`: `#F3E6CE`，方格线 `PaperGridLine`: `#E5D4B8`
  - 深焙墨字 `InkRoast`: `#2B1A11`，次墨 `InkMuted`: `#7B604C`，焦糖印章 `StampCaramel`: `#C26C14`
  - 莫兰迪和纸胶带 4 色：`#CCA2C198`（抹茶）、`#CCF2C578`（蜜糖）、`#CCE9B1A4`（蜜桃）、`#CCA4BDCE`（雾蓝）
  - 莫兰迪标签底色 / 字色：(`#E8F0E3`/`#47693B`), (`#F9EBD2`/`#9C5B14`), (`#F8E5DF`/`#9E4B3C`), (`#E4EEF3`/`#3C6378`)
- **像素红心（9×8 点阵，对照 `PixelHeartIcon.kt`）**：
  - 填充红 `#FF4D5A`、暗部 `#C82838`、高光 `#FFD6DA`

### 5.2 关键交互细节（真机实测打磨结论）
1. **拍照识别不弹二级菜单**：首页「拍照识别」按钮和小组件「拍照」按钮点击后**直接拉起相机**，拍完自动离线 OCR 记入今日记录并弹出 Toast/Snackbar 提示。
2. **「记一杯」承载完整录入**：次按钮命名为「记一杯」，弹出 BottomSheet 内含 3 个模式（选饮品 / 拍照与相册杯贴识别 / 自定义），顶部共享快捷时间选择（刚刚 / 30分前 / 1小时前 / 2小时前 / 自选时刻）。
3. **统一左滑删除**：首页「今日记录」与手账页卡片均去掉行尾常驻垃圾桶，改用 iOS 原生手感左滑露出红色垃圾桶删除（SwiftUI `swipeActions` 原生支持，体验更丝滑）。
4. **手账新建与编辑**：点击任意记录或手账卡片进入完整编辑页；支持修改名称、品牌、店铺、饮品图标类型、实际 mg（含半杯/七分/整杯/+浓缩快捷片）、实付价格、日期与时间、风味印象标签、城市邮戳、笔记、像素红心评分、照片；新建手账时「同步加入今日饮用记录」默认**关闭**。
5. **分享长图注意防遮挡**：热敏月度小票底部 Code-128 条形码与底部锯齿边缘之间需留足安全间距，避免重叠（参考 `ShareCardRenderer.kt` 纵坐标排版）。

---

## 6. 跨端 JSON 备份兼容格式（`BackupManager.kt`）

导出的 `.json` 文件结构如下，iOS 与 Android 应保持字段名完全一致，便于用户跨系统迁移数据：

```json
{
  "version": 2,
  "exportedAtMillis": 1795700000000,
  "settings": {
    "dailyLimitMg": 400,
    "halfLifeHours": 5.0,
    "bedtimeHour": 23,
    "bedtimeMinute": 0,
    "bedtimeSafeThresholdMg": 50
  },
  "quickSlots": [
    { "id": "luckin_iced_americano", "shortName": "美式", "brand": "瑞幸咖啡", "kind": "americano", "caffeineMg": 150, "price": 9.9 }
  ],
  "records": [
    {
      "drinkId": "luckin_coconut_latte",
      "displayName": "生椰拿铁",
      "brand": "瑞幸咖啡",
      "shopName": "",
      "kind": "latte",
      "caffeineMg": 150.0,
      "price": 12.9,
      "timestampMillis": 1795680000000,
      "isJournal": true,
      "countInIntake": true,
      "city": "上海",
      "rating": 5,
      "tagsCsv": "醇厚丝滑,回购必点",
      "note": "冰椰奶香很清爽",
      "photoPath": ""
    }
  ]
}
```
导入合并时按 `(timestampMillis, displayName, caffeineMg.roundToInt())` 去重，不覆盖已有记录。
