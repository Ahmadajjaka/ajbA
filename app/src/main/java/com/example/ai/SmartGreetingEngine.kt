package com.example.ai

import com.example.core.i18n.AppLanguage
import com.example.core.util.DateUtils
import com.example.domain.model.SpeechStyle
import com.example.domain.model.TimePeriod
import java.util.Calendar

data class SmartGreetingResult(
    val period: TimePeriod,
    val primaryGreeting: String,
    val subPrompt: String,
)

class SmartGreetingEngine {

    private val recentIndexByPeriod = mutableMapOf<TimePeriod, Int>()

    fun nextGreeting(
        nowMillis: Long = System.currentTimeMillis(),
        language: AppLanguage,
        speechStyle: SpeechStyle,
        username: String,
        morningStart: Int = 4,
        noonStart: Int = 12,
        afternoonStart: Int = 15,
        eveningStart: Int = 18,
        nightStart: Int = 21,
        rotationSeed: Int? = null,
    ): SmartGreetingResult {
        val hour = Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.HOUR_OF_DAY)
        val period = DateUtils.classifyTimePeriod(
            hour = hour,
            morningStart = morningStart,
            noonStart = noonStart,
            afternoonStart = afternoonStart,
            eveningStart = eveningStart,
            nightStart = nightStart,
        )
        val useEnglish = language == AppLanguage.EN || speechStyle == SpeechStyle.ENGLISH
        val pool = if (useEnglish) englishPool(period) else arabicPool(period, speechStyle)
        val prevIdx = recentIndexByPeriod[period] ?: -1
        val nextIdx = if (rotationSeed != null) {
            kotlin.math.abs(rotationSeed) % pool.size
        } else {
            (prevIdx + 1) % pool.size
        }
        recentIndexByPeriod[period] = nextIdx

        val raw = pool[nextIdx]
        val personalized = if (username.isNotBlank() && nextIdx % 2 == 0) {
            if (useEnglish) "$raw, $username" else "$raw يا $username"
        } else {
            raw
        }

        val subPrompt = when {
            useEnglish -> when (period) {
                TimePeriod.MORNING -> "Let's shape your morning calmly and clearly."
                TimePeriod.NOON -> "Keep your midday momentum flowing."
                TimePeriod.AFTERNOON -> "Steady progress through your afternoon."
                TimePeriod.EVENING -> "Time to reflect and review your achievements."
                TimePeriod.NIGHT -> "Winding down peacefully for tomorrow."
            }
            speechStyle == SpeechStyle.ARABIC_FUSHA -> when (period) {
                TimePeriod.MORNING -> "لنبدأ يومك بهمة ووضوح وتنظيم."
                TimePeriod.NOON -> "تابع خططك في منتصف النهار بثبات."
                TimePeriod.AFTERNOON -> "أنجز ما تبقى من مهام العصر بهدوء."
                TimePeriod.EVENING -> "حان وقت مراجعة إنجازات اليوم بتأنٍ."
                TimePeriod.NIGHT -> "استعد لراحة هادئة وترتيب مهام الغد."
            }
            else -> when (period) {
                TimePeriod.MORNING -> "خلّنا نرتب بداية يومك بهدوء ونشاط."
                TimePeriod.NOON -> "خلّنا نشوف كيف ماشية مهامك اليوم."
                TimePeriod.AFTERNOON -> "بقيت خطوات بسيطة ونخلص مهام العصر."
                TimePeriod.EVENING -> "صار وقت نراجع اللي أنجزناه اليوم."
                TimePeriod.NIGHT -> "ارتاح شوي ولا تنسى نجهز جدول بكرة."
            }
        }

        return SmartGreetingResult(
            period = period,
            primaryGreeting = personalized,
            subPrompt = subPrompt,
        )
    }

    private fun arabicPool(period: TimePeriod, style: SpeechStyle): List<String> {
        return when (period) {
            TimePeriod.MORNING -> if (style == SpeechStyle.ARABIC_FUSHA) {
                listOf(
                    "صباح الخير ☀️",
                    "صباحك جميل ومليء بالإنجازات",
                    "استيقظ، هناك يوم جديد ومشرق ينتظرك!",
                    "أتمنى لك صباحاً مباركاً ويوماً رائعاً",
                )
            } else {
                listOf(
                    "صباح الخير والنور ☀️",
                    "صباحك حلو ومليان إنجاز!",
                    "يوم جديد وفرصة جديدة بانتظارك!",
                    "أتمنى لك اليوم كل التوفيق والراحة",
                )
            }
            TimePeriod.NOON -> listOf(
                "أهلاً بك، أتمنى أن يكون يومك جميلاً",
                "حان وقت متابعة خططك في منتصف اليوم",
                "كيف تسير مهامك اليوم؟",
                "طاب نهارك، لنواصل الإنجاز بهدوء",
            )
            TimePeriod.AFTERNOON -> listOf(
                "أسعد الله مساءك المبكر",
                "بقيت بعض المهام، لننجزها بهدوء",
                "أتمنى أن يكون يومك مثمراً حتى الآن",
                "عصر هادئ ومنظم بإذن الله",
            )
            TimePeriod.EVENING -> listOf(
                "مساء الخير 🌙",
                "مساؤك هادئ وجميل",
                "حان وقت مراجعة ما أنجزته اليوم",
                "مساء السكينة والإنجاز",
            )
            TimePeriod.NIGHT -> listOf(
                "ليلة هادئة وسعيدة",
                "لا تنسَ ترتيب مهام الغد قبل النوم",
                "حان وقت الراحة، لقد بذلت جهداً طيباً اليوم",
                "تصبح على خير، دعنا نطمئن على جدول الغد",
            )
        }
    }

    private fun englishPool(period: TimePeriod): List<String> = when (period) {
        TimePeriod.MORNING -> listOf(
            "Good Morning ☀️",
            "Wishing you a bright and productive morning",
            "Rise and shine — a fresh day awaits!",
            "Have a wonderful, focused morning",
        )
        TimePeriod.NOON -> listOf(
            "Hello there, hope your day is going well",
            "Time for a gentle midday check-in",
            "How are your plans progressing today?",
        )
        TimePeriod.AFTERNOON -> listOf(
            "Good Afternoon",
            "A few tasks remain — let's finish smoothly",
            "Hope your afternoon is calm and fruitful",
        )
        TimePeriod.EVENING -> listOf(
            "Good Evening 🌙",
            "Wishing you a peaceful evening",
            "Time to review what you accomplished today",
        )
        TimePeriod.NIGHT -> listOf(
            "Have a restful night",
            "Don't forget to glance at tomorrow's plan",
            "Time to unwind — you did well today",
        )
    }
}
