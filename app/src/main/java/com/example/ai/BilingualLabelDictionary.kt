package com.example.ai

object BilingualLabelDictionary {
    private val map: Map<String, List<String>> = mapOf(
        "dog" to listOf("كلب", "جرو", "حيوان", "أليف", "dog", "puppy", "pet", "canine"),
        "puppy" to listOf("جرو", "كلب", "puppy", "dog"),
        "cat" to listOf("قط", "قطة", "بس", "حيوان", "cat", "kitten", "feline", "pet"),
        "bird" to listOf("طائر", "عصفور", "حمامة", "bird"),
        "animal" to listOf("حيوان", "حيوانات", "animal", "pet"),
        "car" to listOf("سيارة", "مركبة", "عربة", "car", "vehicle", "auto"),
        "vehicle" to listOf("مركبة", "سيارة", "نقل", "vehicle", "car"),
        "bicycle" to listOf("دراجة", "بسكليت", "bicycle", "bike"),
        "food" to listOf("طعام", "أكل", "وجبة", "طبق", "food", "meal", "dish"),
        "fruit" to listOf("فاكهة", "فواكه", "fruit"),
        "coffee" to listOf("قهوة", "فنجان", "كافيه", "coffee", "cup"),
        "cake" to listOf("كيك", "حلوى", "تورتة", "cake", "dessert"),
        "book" to listOf("كتاب", "كتب", "قراءة", "دراسة", "book", "reading", "study"),
        "paper" to listOf("ورقة", "مستند", "وثيقة", "فاتورة", "paper", "document", "receipt"),
        "document" to listOf("مستند", "وثيقة", "ملف", "عقد", "فاتورة", "document", "file", "pdf"),
        "text" to listOf("نص", "كتابة", "وثيقة", "مستند", "text", "writing"),
        "person" to listOf("شخص", "إنسان", "صورة شخصية", "person", "people", "human"),
        "smile" to listOf("ابتسامة", "سعادة", "وجه", "smile", "happy"),
        "selfie" to listOf("سيلفي", "صورة شخصية", "وجه", "selfie", "portrait"),
        "family" to listOf("عائلة", "أسرة", "أهل", "family"),
        "child" to listOf("طفل", "أطفال", "ولد", "بنت", "child", "kid"),
        "flower" to listOf("وردة", "زهرة", "زهور", "نبات", "flower", "rose"),
        "plant" to listOf("نبات", "زرع", "شجرة", "طبيعة", "plant", "nature"),
        "tree" to listOf("شجرة", "أشجار", "حديقة", "غابة", "tree", "park"),
        "sky" to listOf("سماء", "غيم", "سحاب", "sky", "cloud"),
        "sunset" to listOf("غروب", "شمس", "مساء", "sunset", "sun"),
        "beach" to listOf("شاطئ", "بحر", "صيف", "beach", "sea"),
        "mountain" to listOf("جبل", "جبال", "طبيعة", "mountain"),
        "building" to listOf("مبنى", "عمارة", "بناء", "مدينة", "building", "architecture"),
        "house" to listOf("منزل", "بيت", "دار", "house", "home"),
        "room" to listOf("غرفة", "صالون", "مكتب", "room", "interior"),
        "computer" to listOf("حاسوب", "كمبيوتر", "لابتوب", "شاشة", "computer", "laptop"),
        "laptop" to listOf("لابتوب", "كمبيوتر", "حاسوب", "عمل", "laptop", "computer"),
        "phone" to listOf("هاتف", "جوال", "موبايل", "phone", "mobile"),
        "screenshot" to listOf("لقطة شاشة", "سكرين شوت", "شاشة", "screenshot", "screen"),
        "desk" to listOf("مكتب", "طاولة", "عمل", "دراسة", "desk", "office"),
        "bag" to listOf("حقيبة", "شنطة", "سفر", "bag"),
        "watch" to listOf("ساعة", "وقت", "watch", "clock"),
        "clothes" to listOf("ملابس", "ثياب", "قميص", "clothes"),
        "shoe" to listOf("حذاء", "أحذية", "shoe"),
        "mosque" to listOf("مسجد", "جامع", "صلاة", "mosque"),
        "money" to listOf("مال", "نقود", "فاتورة", "حساب", "money", "bill", "receipt"),
    )

    fun expandEnglishLabelsToArabic(englishLabels: List<String>): Pair<String, String> {
        val enTokens = linkedSetOf<String>()
        val arTokens = linkedSetOf<String>()
        englishLabels.forEach { raw ->
            val clean = raw.trim().lowercase()
            if (clean.isNotEmpty()) {
                enTokens += clean
                map[clean]?.forEach { syn ->
                    if (syn.any { it in '\u0600'..'\u06FF' }) arTokens += syn else enTokens += syn
                }
                // Partial key match
                map.entries.forEach { (k, syns) ->
                    if (clean.contains(k) || k.contains(clean)) {
                        syns.forEach { syn ->
                            if (syn.any { it in '\u0600'..'\u06FF' }) arTokens += syn else enTokens += syn
                        }
                    }
                }
            }
        }
        return enTokens.joinToString(", ") to arTokens.joinToString(", ")
    }

    fun normalizeArabic(input: String): String {
        return input.lowercase()
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ة', 'ه')
            .replace('ى', 'ي')
            .replace(Regex("[\u064B-\u065F]"), "")
            .trim()
    }
}
