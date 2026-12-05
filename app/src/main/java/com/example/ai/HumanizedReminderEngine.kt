package com.example.ai

import com.example.core.i18n.AppLanguage
import com.example.core.util.DateUtils
import com.example.data.local.db.TaskEntity
import com.example.domain.model.SpeechStyle
import com.example.domain.model.TaskCategory
import com.example.domain.model.TaskPriority
import com.example.domain.model.TimePeriod
import java.util.Calendar
import java.util.concurrent.atomic.AtomicInteger

data class HumanizedMessage(
    val title: String,
    val notificationBody: String,
    val spokenScript: String,
)

class HumanizedReminderEngine {

    private val rotationCounter = AtomicInteger(0)

    fun buildCompanionBriefing(
        nowMillis: Long,
        tasks: List<TaskEntity>,
        language: AppLanguage,
        speechStyle: SpeechStyle,
        use24Hour: Boolean,
        username: String,
        quietHoursActive: Boolean,
    ): String {
        val useEn = language == AppLanguage.EN || speechStyle == SpeechStyle.ENGLISH
        val todayStart = DateUtils.startOfDayMillis(nowMillis)
        val todayEnd = DateUtils.endOfDayMillis(nowMillis)
        val todayTasks = tasks.filter { it.dueAtMillis in todayStart..todayEnd }
        val pendingToday = todayTasks.filter { !it.isCompleted }.sortedBy { it.dueAtMillis }
        val overdue = tasks.filter { !it.isCompleted && it.dueAtMillis < nowMillis - 60_000L }
            .sortedBy { it.dueAtMillis }
        val completedToday = todayTasks.count { it.isCompleted }
        val hour = Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.HOUR_OF_DAY)
        val period = DateUtils.classifyTimePeriod(hour)

        val upcomingSoon = pendingToday.firstOrNull { (it.dueAtMillis - nowMillis) in 0..(20 * 60_000L) }
        if (upcomingSoon != null) {
            val mins = ((upcomingSoon.dueAtMillis - nowMillis) / 60_000L).coerceAtLeast(1L)
            return if (useEn) {
                "Hi${if (username.isNotBlank()) " $username" else ""}! Just a friendly reminder that \"${upcomingSoon.title}\" is coming up in $mins minutes."
            } else if (speechStyle == SpeechStyle.ARABIC_FUSHA) {
                "مرحباً! أود تذكيرك بأن موعد \"${upcomingSoon.title}\" قد اقترب، ولم يتبقَّ سوى $mins دقيقة. استعد من فضلك."
            } else {
                "مرحباً! حبيت أذكرك أن موعد \"${upcomingSoon.title}\" اقترب. بقيت $mins دقيقة، جهّز نفسك."
            }
        }

        if (overdue.isNotEmpty()) {
            val firstOverdue = overdue.first()
            return if (useEn) {
                "It looks like \"${firstOverdue.title}\" hasn't been completed yet. Would you like to pick a new time for it?"
            } else {
                "يبدو أنك لم تنجز \"${firstOverdue.title}\" بعد. هل ترغب أن نحدد لها وقتاً جديداً؟"
            }
        }

        if (todayTasks.isNotEmpty() && pendingToday.isEmpty()) {
            return if (useEn) {
                "Wonderful! You completed all $completedToday tasks for today. You deserve some rest."
            } else {
                "ممتاز! أنجزت جميع مهام اليوم ($completedToday). تستحق بعض الراحة الآن."
            }
        }

        if (todayTasks.isEmpty()) {
            return if (useEn) {
                "Your schedule looks calm today. Enjoy your time — if you need to add anything, I'm right here."
            } else {
                "يبدو أن جدولك هادئ اليوم. استمتع بوقتك، وإذا أردت إضافة شيء أنا هنا."
            }
        }

        val firstTask = pendingToday.first()
        val firstTime = DateUtils.formatTime(firstTask.dueAtMillis, if (useEn) AppLanguage.EN else AppLanguage.AR, use24Hour)
        return when {
            useEn -> when (period) {
                TimePeriod.MORNING -> "Good morning! You have ${pendingToday.size} task(s) today, starting with \"${firstTask.title}\" at $firstTime. Let's begin!"
                TimePeriod.EVENING, TimePeriod.NIGHT -> "Good evening! You completed $completedToday task(s) today and have ${pendingToday.size} remaining. Shall we plan tomorrow?"
                else -> "You have ${pendingToday.size} task(s) ahead today. Next up: \"${firstTask.title}\" at $firstTime."
            }
            period == TimePeriod.MORNING -> "صباح الخير! ☀️ أتمنى لك يوماً جميلاً. لديك اليوم ${pendingToday.size} مهام، وأول موعد لك \"${firstTask.title}\" الساعة $firstTime. لنبدأ يومنا بنشاط!"
            period == TimePeriod.EVENING || period == TimePeriod.NIGHT -> if (quietHoursActive) {
                "ليلة هادئة 🌙 دخلت ساعات الراحة الآن. أنجزت $completedToday مهام اليوم — استرخِ وسأذكرك بمهام الغد في وقتها."
            } else {
                "مساء الخير 🌙 كيف كان يومك؟ أنجزت $completedToday مهام اليوم. هل نرتب خطة الغد معاً؟"
            }
            else -> "أهلاً بك! لديك ${pendingToday.size} مهام متبقية اليوم، والموعد القادم \"${firstTask.title}\" الساعة $firstTime."
        }
    }

    fun buildReminderMessage(
        task: TaskEntity,
        offsetMinutes: Int,
        priorReminderCount: Int,
        language: AppLanguage,
        speechStyle: SpeechStyle,
        nowMillis: Long = System.currentTimeMillis(),
    ): HumanizedMessage {
        val useEn = language == AppLanguage.EN || speechStyle == SpeechStyle.ENGLISH
        val hour = Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.HOUR_OF_DAY)
        val period = DateUtils.classifyTimePeriod(hour)
        val variant = (rotationCounter.getAndIncrement() + priorReminderCount) % 3
        val category = task.categoryEnum()
        val isUrgent = task.priorityEnum() == TaskPriority.URGENT || task.priorityEnum() == TaskPriority.IMPORTANT
        val titleName = task.title

        if (useEn) {
            if (task.isWakeUpAlarm || category == TaskCategory.WORSHIP) {
                val title = "Good Morning ☀️ Time to Wake Up"
                val body = "Don't forget: $titleName"
                val speech = "Good morning! It is time to wake up. Don't forget $titleName. Wishing you a blessed day."
                return HumanizedMessage(title, body, speech)
            }
            if (offsetMinutes > 0) {
                val title = "Coming up in $offsetMinutes minutes"
                val body = "Friendly heads-up for: $titleName"
                val speech = "Hello! Just a gentle reminder that $titleName starts in $offsetMinutes minutes. Please get ready."
                return HumanizedMessage(title, body, speech)
            }
            val title = when (period) {
                TimePeriod.MORNING -> "Good Morning ☀️ Time for your plan"
                TimePeriod.EVENING, TimePeriod.NIGHT -> "Good Evening 🌙 Scheduled Reminder"
                else -> if (isUrgent) "Important Reminder" else "Friendly YAWMI Reminder"
            }
            val speech = when (variant) {
                0 -> "It is now time for $titleName that you added to your schedule. Are you ready?"
                1 -> "Friendly reminder from YAWMI: your scheduled task $titleName is due right now."
                else -> "Hello! It is time to begin $titleName."
            }
            return HumanizedMessage(title, titleName, speech)
        }

        // Arabic Fusha / Friendly personalized phrasing
        if (task.isWakeUpAlarm || category == TaskCategory.WORSHIP) {
            val title = if (period == TimePeriod.MORNING) "صباح الخير ☀️ حان وقت الاستيقاظ" else "تنبيه هام 🌙"
            val body = "لا تنسَ: $titleName"
            val speech = if (period == TimePeriod.MORNING) {
                "صباح الخير! حان وقت الاستيقاظ. لا تنسَ موعد $titleName. أتمنى لك يوماً مباركاً."
            } else {
                "حان الآن موعد $titleName. أتمنى لك التوفيق والبركة."
            }
            return HumanizedMessage(title, body, speech)
        }

        if (offsetMinutes > 0) {
            val title = "اقترب موعدك! بقي $offsetMinutes دقائق"
            val body = "استعد لمهمة: $titleName"
            val speech = if (speechStyle == SpeechStyle.ARABIC_FUSHA) {
                "مرحباً! أحببت تذكيرك بأن موعد $titleName قد اقترب. بقيت $offsetMinutes دقائق، استعد من فضلك."
            } else {
                "مرحباً! حبيت أذكرك أن موعد $titleName اقترب. بقيت $offsetMinutes دقائق، جهّز نفسك."
            }
            return HumanizedMessage(title, body, speech)
        }

        if (priorReminderCount > 0) {
            val title = "متابعة لطيفة لموعدك"
            val body = "هل بدأت بمهمة: $titleName؟"
            val speech = "تذكير لطيف: لم تؤكد إنجاز $titleName بعد. هل ترغب بالبدء الآن أم تأجيلها؟"
            return HumanizedMessage(title, body, speech)
        }

        val title = when (period) {
            TimePeriod.MORNING -> listOf("صباح الخير ☀️ حان موعد مهمتك!", "بداية موفقة! حان وقت التنفيذ").getOrElse(variant % 2) { "صباح الخير ☀️" }
            TimePeriod.NOON, TimePeriod.AFTERNOON -> listOf("حان الآن وقت المهمة التي خططت لها", "تذكير لطيف بموعدك الآن").getOrElse(variant % 2) { "تذكير لطيف" }
            TimePeriod.EVENING, TimePeriod.NIGHT -> listOf("مساء الخير 🌙 حان موعد مهمتك", "تذكير مسائي لطيف 🌙").getOrElse(variant % 2) { "مساء الخير 🌙" }
        }
        val body = if (isUrgent) "موعد مهم: $titleName" else "لا تنسَ: $titleName"
        val speech = when (variant) {
            0 -> "حان الآن وقت $titleName التي أضفتها إلى جدولك. هل أنت مستعد؟"
            1 -> "مرحباً! حان موعد $titleName الآن. أتمنى لك إنجازاً موفقاً."
            else -> "تذكير شخصي من يومي: حان وقت البدء بمهمة $titleName."
        }
        return HumanizedMessage(title, body, speech)
    }
}
