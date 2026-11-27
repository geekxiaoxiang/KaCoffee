package com.kacoffee.app.domain

import com.kacoffee.app.data.DrinkPreset

data class ParsedCupLabel(
    val displayName: String,
    val brand: String,
    val sizeLabel: String,
    val kind: String,
    val estimatedCaffeineMg: Int,
    val estimatedPrice: Double,
    val confidenceTag: String,
    val matchedDrinkId: String = "ocr",
    val shopName: String = "",
    val city: String = ""
)

object OcrLabelParser {
    private val brandAliases: List<Pair<List<String>, String>> = listOf(
        listOf("瑞幸咖啡", "瑞幸", "luckin") to "瑞幸咖啡",
        listOf("星巴克", "starbucks") to "星巴克",
        listOf("霸王茶姬", "chagee") to "霸王茶姬",
        listOf("古茗", "goodme") to "古茗",
        listOf("库迪咖啡", "库迪", "cotti") to "库迪咖啡",
        listOf("manner") to "Manner",
        listOf("m stand", "mstand") to "M Stand",
        listOf("seesaw") to "Seesaw",
        listOf("喜茶", "heytea") to "喜茶",
        listOf("茶百道") to "茶百道",
        listOf("奈雪的茶", "奈雪") to "奈雪的茶",
        listOf("沪上阿姨") to "沪上阿姨",
        listOf("蜜雪冰城") to "蜜雪冰城",
        listOf("一点点") to "一点点",
        listOf("tims", "天好咖啡") to "Tims",
        listOf("蓝瓶", "blue bottle") to "蓝瓶咖啡",
        listOf("皮爷", "peet") to "皮爷咖啡",
        listOf("红牛", "red bull") to "红牛",
        listOf("魔爪", "monster") to "魔爪"
    )

    private val knownCities = listOf(
        "上海", "北京", "深圳", "广州", "杭州", "成都", "重庆", "南京", "苏州",
        "武汉", "长沙", "西安", "厦门", "青岛", "宁波", "合肥", "大理", "丽江",
        "昆明", "三亚", "天津", "郑州", "福州", "无锡", "珠海", "香港", "澳门", "台北", "东京", "京都", "首尔"
    )

    private val knownDrinkPatterns = listOf(
        "燕麦曲奇拿铁", "生椰拿铁", "丝绒拿铁", "厚乳拿铁", "桂花燕麦拿铁", "桂花拿铁", "香草拿铁", "焦糖玛奇朵",
        "冰美式", "热美式", "加浓美式", "标准美式", "鲜萃美式咖啡", "美式咖啡", "澳白", "馥芮白", "卡布奇诺", "摩卡", "脏脏咖啡", "Dirty", "拿铁", "浓缩咖啡",
        "气致冷萃", "冷萃冰咖啡", "冷萃咖啡", "冷萃", "瑰夏手冲", "耶加雪菲", "手冲咖啡", "手冲滴滤", "手冲",
        "伯牙绝弦", "万里木兰", "花田乌龙", "桂馥兰香", "云岭茉莉白", "云岭茉莉", "轻乳茶", "茉莉绿茶", "抹茶拿铁", "乌龙奶茶", "珍珠奶茶",
        "红牛", "魔爪", "可乐"
    )

    private val currencyPriceRegex = Regex("""(?:¥|￥|RMB)\s*(\d+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE)
    private val yuanPriceRegex = Regex("""(\d+(?:\.\d{1,2})?)\s*元""")

    // Noise patterns: pickup numbers, order codes, timestamps, dates, cup counters, generic footer phrases
    private val orderCodeRegex = Regex(
        """(?:取餐码|取杯号|取餐号|单号|订单号|流水号|序号|编号)?[:：\s#]*(?:NO\.?\s*\d+|[A-Za-z]{1,3}[-_ ]?\d{2,6}|#\d{1,5}|\b\d{4,}\b)""",
        RegexOption.IGNORE_CASE
    )
    private val dateTimeRegex = Regex("""\d{4}[-/.年]\d{1,2}[-/.月]\d{1,2}日?|\d{1,2}:\d{2}(?::\d{2})?""")
    private val volumeRegex = Regex("""\b\d{2,4}\s*ml\b""", RegexOption.IGNORE_CASE)
    private val modifierNoiseRegex = Regex(
        """少冰|去冰|正常冰|标准冰|多冰|常温|热饮|冰饮|全糖|标准糖|七分糖|半糖|五分糖|三分糖|微糖|不另外加糖|无糖|少糖|打包|堂食|自提|外送|外卖|第\d+/\d+杯|共\d+杯|建议尽快饮用|请尽快饮用|谢谢惠顾|欢迎光临|扫码点单|门店电话|客服热线""",
        RegexOption.IGNORE_CASE
    )
    private val sizeStripRegex = Regex("""超大杯|特大杯|大杯|中杯|小杯|标准杯|常规杯|标准|venti|grande|tall|short""", RegexOption.IGNORE_CASE)
    private val extraShotRegex = Regex("""加浓缩|双倍浓缩|额外浓缩|extra\s*shot|\+\s*\d?\s*浓缩""", RegexOption.IGNORE_CASE)

    fun normalizeOcrText(rawText: String): String {
        return rawText
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .joinToString(" · ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    fun parse(rawText: String, presets: List<DrinkPreset> = emptyList()): ParsedCupLabel {
        val rawLines = rawText.lines().map { it.trim() }.filter { it.isNotBlank() }
        val text = normalizeOcrText(rawText)
        val lower = text.lowercase()

        // 1. Price extraction (explicit currency or 元 only)
        val explicitPrice = currencyPriceRegex.find(text)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
            ?: yuanPriceRegex.find(text)?.groupValues?.getOrNull(1)?.toDoubleOrNull()

        // 2. Brand detection (canonical brand name)
        val detectedBrand = brandAliases.firstOrNull { (aliases, _) ->
            aliases.any { text.contains(it, ignoreCase = true) }
        }?.second ?: "探店新品"

        // 3. Size / portion detection
        val sizeLabel = when {
            Regex("""超大杯|特大杯|venti|591\s*ml|600\s*ml|700\s*ml""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "超大杯"
            Regex("""大杯|grande|473\s*ml|480\s*ml|500\s*ml""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "大杯"
            Regex("""中杯|tall|355\s*ml|350\s*ml""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "中杯"
            Regex("""标准杯|常规杯|标准""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "标准杯"
            Regex("""小杯|short|240\s*ml|250\s*ml""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "小杯"
            else -> ""
        }

        // 4. Optional shop name & city extraction (super useful for journal photo auto-fill!)
        val detectedCity = knownCities.firstOrNull { text.contains(it) } ?: ""
        val detectedShop = rawLines.firstOrNull { line ->
            (line.contains("店") || line.contains("门店") || line.contains("咖啡馆")) &&
                !line.contains("扫码") && line.length in 2..20
        }?.replace(Regex("""^(?:门店|店铺)[:：\s]*"""), "")
            ?.replace(orderCodeRegex, "")
            ?.trim()
            ?: ""

        // 5. Extract clean drink name (focus on drink name, NEVER pickup/order numbers!)
        val matchedKeywordDrink = knownDrinkPatterns.firstOrNull { text.contains(it, ignoreCase = true) }
        val cleanedDrinkName = matchedKeywordDrink ?: extractCleanNameFromLines(rawLines, detectedBrand, detectedShop)

        val hasExtraShot = extraShotRegex.containsMatchIn(lower)

        // 6. Match against local preset database first!
        val matchedPreset = findBestPresetMatch(
            presets = presets,
            brand = detectedBrand,
            drinkName = cleanedDrinkName,
            fullLowerText = lower,
            sizeLabel = sizeLabel
        )

        if (matchedPreset != null) {
            val extraMg = if (hasExtraShot && matchedPreset.caffeinePerExtraShotMg > 0) matchedPreset.caffeinePerExtraShotMg else 0
            val finalMg = matchedPreset.caffeineMg + extraMg
            val finalPrice = explicitPrice ?: matchedPreset.price
            val displayWithSize = buildDisplayName(cleanedDrinkName.ifBlank { matchedPreset.shortName }, sizeLabel, hasExtraShot)
            val tag = buildString {
                append("饮品库匹配")
                if (sizeLabel.isNotBlank()) append(" · $sizeLabel")
            }
            return ParsedCupLabel(
                displayName = displayWithSize,
                brand = matchedPreset.brand,
                sizeLabel = sizeLabel,
                kind = matchedPreset.kind,
                estimatedCaffeineMg = finalMg,
                estimatedPrice = finalPrice,
                confidenceTag = tag,
                matchedDrinkId = matchedPreset.id,
                shopName = detectedShop,
                city = detectedCity
            )
        }

        // 7. Fallback category & size rules when no exact preset matches
        var mg = 150
        var tag = "品类规则估算"
        var kind = "americano"
        when {
            Regex("低因|decaf|脱因").containsMatchIn(lower) -> { mg = 15; tag = "低因估算"; kind = "americano" }
            Regex("冷萃|cold\\s*brew").containsMatchIn(lower) -> { mg = 205; tag = "冷萃估算"; kind = "coldbrew" }
            Regex("三份|加浓(?!缩)|超大杯|venti").containsMatchIn(lower) -> {
                mg = 225
                tag = "加浓估算"
                kind = if (Regex("拿铁|dirty|澳白|卡布|摩卡|latte").containsMatchIn(lower)) "latte" else "americano"
            }
            Regex("美式|americano").containsMatchIn(lower) -> { mg = 160; tag = "美式估算"; kind = "americano" }
            Regex("拿铁|dirty|澳白|卡布|摩卡|latte").containsMatchIn(lower) -> { mg = 150; tag = "奶咖估算"; kind = "latte" }
            Regex("手冲|瑰夏|耶加|滴滤").containsMatchIn(lower) -> { mg = 115; tag = "手冲估算"; kind = "pourover" }
            Regex("伯牙|万里木兰|轻乳茶|奶茶|乌龙|茉莉|抹茶").containsMatchIn(lower) -> { mg = 110; tag = "茶饮估算"; kind = "tea" }
            Regex("红牛|魔爪|可乐").containsMatchIn(lower) -> { mg = 75; tag = "能量饮估算"; kind = "energy" }
            Regex("单份|小杯").containsMatchIn(lower) -> { mg = 75; tag = "单份估算"; kind = "americano" }
        }
        if (hasExtraShot && mg < 220) mg += 75
        if (sizeLabel == "小杯" && mg > 90 && !hasExtraShot) mg = (mg * 0.75).toInt()

        val displayWithSize = buildDisplayName(cleanedDrinkName, sizeLabel, hasExtraShot)
        val fullTag = if (sizeLabel.isNotBlank()) "$tag · $sizeLabel" else tag

        return ParsedCupLabel(
            displayName = displayWithSize,
            brand = detectedBrand,
            sizeLabel = sizeLabel,
            kind = kind,
            estimatedCaffeineMg = mg,
            estimatedPrice = explicitPrice ?: 25.0,
            confidenceTag = fullTag,
            matchedDrinkId = "ocr",
            shopName = detectedShop,
            city = detectedCity
        )
    }

    private fun buildDisplayName(baseName: String, sizeLabel: String, hasExtraShot: Boolean): String {
        val core = baseName.trim().ifBlank { "杯贴饮品" }
        val withSize = if (sizeLabel.isNotBlank() && !core.contains(sizeLabel)) "$core($sizeLabel)" else core
        val withShot = if (hasExtraShot && !withSize.contains("浓缩")) "$withSize+浓缩" else withSize
        return withShot.take(22)
    }

    private fun extractCleanNameFromLines(rawLines: List<String>, brand: String, shopName: String): String {
        val brandAliasTokens = brandAliases.flatMap { it.first }
        val candidates = rawLines.mapNotNull { line ->
            if (shopName.isNotBlank() && line.contains(shopName)) return@mapNotNull null
            var cleaned = line
                .replace(currencyPriceRegex, "")
                .replace(yuanPriceRegex, "")
                .replace(dateTimeRegex, "")
                .replace(orderCodeRegex, "")
                .replace(volumeRegex, "")
                .replace(modifierNoiseRegex, "")
                .replace(sizeStripRegex, "")
                .replace(extraShotRegex, "")
            brandAliasTokens.forEach { alias ->
                cleaned = cleaned.replace(alias, "", ignoreCase = true)
            }
            cleaned = cleaned
                .replace(brand, "", ignoreCase = true)
                .replace(Regex("""[·\-|/()（）【】\[\]：:]+"""), " ")
                .replace(Regex("""\s+"""), " ")
                .trim()
            if (cleaned.length < 2 || cleaned.all { it.isDigit() || it.isWhitespace() }) null else cleaned
        }
        return candidates.maxByOrNull { it.length }?.take(18) ?: "杯贴饮品"
    }

    private fun findBestPresetMatch(
        presets: List<DrinkPreset>,
        brand: String,
        drinkName: String,
        fullLowerText: String,
        sizeLabel: String
    ): DrinkPreset? {
        if (presets.isEmpty()) return null
        val brandLower = brand.lowercase()
        val nameLower = drinkName.lowercase()

        var bestPreset: DrinkPreset? = null
        var bestScore = 0

        for (p in presets) {
            var score = 0
            val pBrand = p.brand.lowercase()
            val pShort = p.shortName.lowercase()
            val pName = p.name.lowercase()

            val brandMatched = brand != "探店新品" && (
                pBrand == brandLower ||
                    pBrand.contains(brandLower) ||
                    brandLower.contains(pBrand)
                )
            if (brandMatched) score += 45

            val exactNameMatch = (nameLower.isNotBlank() && (pName.contains(nameLower) || nameLower.contains(pShort) || fullLowerText.contains(pShort)))
            if (exactNameMatch) score += 55

            // Secondary keyword match (e.g. "美式咖啡" -> "冰美式" / "美式")
            val coreKeywords = listOf("生椰", "伯牙", "万里木兰", "云岭茉莉", "气致冷萃", "冷萃", "加浓美式", "美式", "拿铁", "手冲", "速溶", "红牛", "魔爪", "可乐", "浓缩")
            val kwHit = coreKeywords.firstOrNull { kw ->
                (nameLower.contains(kw) || fullLowerText.contains(kw)) && (pName.contains(kw) || pShort.contains(kw))
            }
            if (kwHit != null) {
                score += if (kwHit.length >= 3) 45 else 30
            }

            if (sizeLabel.isNotBlank() && pName.contains(sizeLabel)) {
                score += 25
            }

            // Avoid matching a different brand's preset when user clearly scanned a known brand not in presets (e.g. M Stand)
            if (brand != "探店新品" && !brandMatched) {
                score -= 40
            }

            if (score > bestScore) {
                bestScore = score
                bestPreset = p
            }
        }
        return if (bestScore >= 75) bestPreset else null
    }
}
