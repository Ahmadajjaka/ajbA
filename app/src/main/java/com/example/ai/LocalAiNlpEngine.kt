package com.example.ai

import com.example.core.i18n.AppLanguage
import com.example.core.util.DateUtils
import com.example.data.local.db.IndexedMediaEntity
import com.example.data.local.db.TaskEntity
import com.example.data.repository.DecryptedJournal
import com.example.domain.model.AlertMode
import com.example.domain.model.RecurrenceType
import com.example.domain.model.TaskCategory
import com.example.domain.model.TaskPriority
import java.util.Calendar

data class AiTaskDraft(
    val title: String,
    val dueAtMillis: Long,
    val endAtMillis: Long? = null,
    val category: TaskCategory = TaskCategory.PERSONAL,
    val priority: TaskPriority = TaskPriority.NORMAL,
    val recurrenceType: RecurrenceType = RecurrenceType.NONE,
    val alertMode: AlertMode = AlertMode.STANDARD_SOUND,
    val isWakeUpAlarm: Boolean = false,
    val conflicts: List<TaskEntity> = emptyList(),
)

data class AiAssistantResponse(
    val text: String,
    val draftTask: AiTaskDraft? = null,
    val matchedMedia: List<IndexedMediaEntity> = emptyList(),
    val referencedTasks: List<TaskEntity> = emptyList(),
    val referencedJournals: List<DecryptedJournal> = emptyList(),
    val speakableSummary: String? = null,
)

class LocalAiNlpEngine {

    fun processQuery(
        rawInput: String,
        language: AppLanguage,
        tasks: List<TaskEntity>,
        journals: List<DecryptedJournal>,
        searchMedia: suspend (String) -> List<IndexedMediaEntity>,
        nowMillis: Long = System.currentTimeMillis(),
    ): AiAssistantResponse? = null // Use suspend version below

    suspend fun handlePrompt(
        rawInput: String,
        language: AppLanguage,
        tasks: List<TaskEntity>,
        journals: List<DecryptedJournal>,
        searchMedia: suspend (String) -> List<IndexedMediaEntity>,
        llmGenerator: (suspend (String) -> String?)? = null,
        nowMillis: Long = System.currentTimeMillis(),
    ): AiAssistantResponse {
        val input = rawInput.trim()
        val norm = BilingualLabelDictionary.normalizeArabic(input)
        val isArabicInput = input.any { it in '\u0600'..'\u06FF' } || language == AppLanguage.AR

        // 1. Media / Photo / File semantic search intent
        if (isMediaSearchIntent(norm)) {
            val queryTerm = extractMediaSearchTerm(input)
            val matches = searchMedia(queryTerm)
            val msg = if (matches.isEmpty()) {
                if (isArabicInput) {
                    "لم أجد صوراً أو ملفات مطابقة لوصف \"$queryTerm\" في الفهرس المحلي بعد. جرّب فهرسة صور الهاتف أو حفظ ملف جديد من تبويب (بحث الصور والملفات)."
                } else {
                    "No indexed local photos or files matched \"$queryTerm\" yet. Try indexing your phone photos or saving files in the Photo & File Search tab."
                }
            } else {
                if (isArabicInput) {
                    "عثرت محلياً على ${matches.size} نتيجة مطابقة لـ \"$queryTerm\":"
                } else {
                    "Found ${matches.size} local match(es) for \"$queryTerm\":"
                }
            }
            return AiAssistantResponse(
                text = msg,
                matchedMedia = matches.take(8),
                speakableSummary = msg,
            )
        }

        // 2. Task creation / Reminder extraction intent
        if (isCreateTaskIntent(norm)) {
            val draft = parseTaskDraft(input, tasks, nowMillis)
            val conflictNote = if (draft.conflicts.isNotEmpty()) {
                val names = draft.conflicts.joinToString("، ") { it.title }
                if (isArabicInput) "\n⚠️ تنبيه تعارض زمني مع: $names" else "\n⚠️ Time conflict with: $names"
            } else {
                if (isArabicInput) "\n✅ الوقت متاح دون تعارض" else "\n✅ Time slot is clear"
            }
            val msg = if (isArabicInput) {
                "جهزت لك مسودة المهمة التالية للمراجعة قبل الحفظ:$conflictNote"
            } else {
                "I prepared this task draft for your confirmation before saving:$conflictNote"
            }
            return AiAssistantResponse(
                text = msg,
                draftTask = draft,
                speakableSummary = if (isArabicInput) {
                    "تم تجهيز مهمة ${draft.title} في ${DateUtils.formatTime(draft.dueAtMillis, AppLanguage.AR)}"
                } else {
                    "Prepared task ${draft.title} at ${DateUtils.formatTime(draft.dueAtMillis, AppLanguage.EN)}"
                },
            )
        }

        // 3. Conflict detection across existing tasks
        if (norm.contains("تعارض") || norm.contains("متعارض") || norm.contains("conflict") || norm.contains("overlap")) {
            val conflicts = findScheduleConflicts(tasks.filter { !it.isCompleted })
            val msg = if (conflicts.isEmpty()) {
                if (isArabicInput) "جدولك منظم تماماً! لا توجد أي مهام متعارضة زمنياً." else "Your schedule is clean! No overlapping tasks detected."
            } else {
                val lines = conflicts.joinToString("\n") { (a, b) ->
                    val time = DateUtils.formatShortDate(a.dueAtMillis, if (isArabicInput) AppLanguage.AR else AppLanguage.EN) +
                        " " + DateUtils.formatTime(a.dueAtMillis, if (isArabicInput) AppLanguage.AR else AppLanguage.EN)
                    "• ${a.title} ↔ ${b.title} ($time)"
                }
                if (isArabicInput) "تم اكتشاف تعارضات زمنية:\n$lines" else "Detected time conflicts:\n$lines"
            }
            return AiAssistantResponse(text = msg, referencedTasks = conflicts.flatMap { listOf(it.first, it.second) }.distinct(), speakableSummary = msg)
        }

        // 4. Tomorrow tasks query or schedule organization
        if (norm.contains("غد") || norm.contains("بكر") || norm.contains("tomorrow")) {
            val tomorrowStart = DateUtils.startOfDayMillis(DateUtils.addDays(nowMillis, 1))
            val tomorrowEnd = DateUtils.endOfDayMillis(tomorrowStart)
            val tomorrowTasks = tasks
                .filter { !it.isCompleted && it.dueAtMillis in tomorrowStart..tomorrowEnd }
                .sortedWith(compareBy<TaskEntity> { it.dueAtMillis }.thenByDescending { it.priorityEnum().weight })

            if (norm.contains("رتب") || norm.contains("نظم") || norm.contains("اقترح") || norm.contains("organize") || norm.contains("suggest")) {
                val freeSlots = findFreeHoursForDay(tomorrowStart, tomorrowTasks)
                val slotsText = freeSlots.take(3).joinToString(" • ") { hr ->
                    String.format("%02d:00", hr)
                }
                val msg = if (isArabicInput) {
                    buildString {
                        append("خطة تنظيم الغد المقترحة:\n")
                        if (tomorrowTasks.isEmpty()) {
                            append("• يومك غداً خالٍ من المواعيد المقيدة.\n")
                        } else {
                            tomorrowTasks.forEach { t ->
                                append("• ${DateUtils.formatTime(t.dueAtMillis, AppLanguage.AR)} — ${t.title} (${t.priorityEnum().arLabel})\n")
                            }
                        }
                        append("\nأفضل الأوقات الفارغة للمهام الجديدة: $slotsText")
                    }
                } else {
                    buildString {
                        append("Suggested plan for tomorrow:\n")
                        if (tomorrowTasks.isEmpty()) {
                            append("• Tomorrow is open.\n")
                        } else {
                            tomorrowTasks.forEach { t ->
                                append("• ${DateUtils.formatTime(t.dueAtMillis, AppLanguage.EN)} — ${t.title} (${t.priorityEnum().enLabel})\n")
                            }
                        }
                        append("\nBest open time slots: $slotsText")
                    }
                }
                return AiAssistantResponse(text = msg, referencedTasks = tomorrowTasks, speakableSummary = msg)
            }

            val msg = if (tomorrowTasks.isEmpty()) {
                if (isArabicInput) "لا توجد مهام مجدولة ليوم غد حتى الآن." else "You have no tasks scheduled for tomorrow yet."
            } else {
                val list = tomorrowTasks.joinToString("\n") { t ->
                    "• ${DateUtils.formatTime(t.dueAtMillis, if (isArabicInput) AppLanguage.AR else AppLanguage.EN)} — ${t.title}"
                }
                if (isArabicInput) "مهامك ليوم غد (${tomorrowTasks.size}):\n$list" else "Your tasks for tomorrow (${tomorrowTasks.size}):\n$list"
            }
            return AiAssistantResponse(text = msg, referencedTasks = tomorrowTasks, speakableSummary = msg)
        }

        // 5. Suggest time for unscheduled/general task
        if (norm.contains("اقترح وقت") || norm.contains("وقت مناسب") || norm.contains("suggest time") || norm.contains("free slot")) {
            val todayStart = DateUtils.startOfDayMillis(nowMillis)
            val todayEnd = DateUtils.endOfDayMillis(todayStart)
            val todayTasks = tasks.filter { !it.isCompleted && it.dueAtMillis in todayStart..todayEnd }
            val freeHours = findFreeHoursForDay(todayStart, todayTasks)
            val currentHour = Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.HOUR_OF_DAY)
            val upcomingSlots = freeHours.filter { it > currentHour }.ifEmpty { listOf(9, 14, 19) }
            val formatted = upcomingSlots.take(3).joinToString(" ، ") { String.format("%02d:00", it) }
            val msg = if (isArabicInput) {
                "بناءً على جدولك اليوم، أفضل الأوقات المناسبة المتاحة هي: $formatted"
            } else {
                "Based on today's schedule, your best open slots are: $formatted"
            }
            return AiAssistantResponse(text = msg, speakableSummary = msg)
        }

        // 6. Unfinished / overdue tasks
        if (norm.contains("لم انجز") || norm.contains("متبقي") || norm.contains("فائت") || norm.contains("متاخر") || norm.contains("unfinished") || norm.contains("overdue") || norm.contains("pending")) {
            val pending = tasks.filter { !it.isCompleted }.sortedBy { it.dueAtMillis }
            val missed = pending.filter { it.dueAtMillis < nowMillis }
            val msg = if (pending.isEmpty()) {
                if (isArabicInput) "أحسنت! جميع مهامك مكتملة حالياً." else "Well done! All tasks are completed."
            } else {
                val lines = pending.take(8).joinToString("\n") { t ->
                    val tag = if (t.dueAtMillis < nowMillis) {
                        if (isArabicInput) "[فائتة]" else "[Overdue]"
                    } else {
                        DateUtils.formatShortDate(t.dueAtMillis, if (isArabicInput) AppLanguage.AR else AppLanguage.EN)
                    }
                    "• $tag ${t.title}"
                }
                if (isArabicInput) {
                    "لديك ${pending.size} مهمة غير مكتملة (منها ${missed.size} فائتة):\n$lines"
                } else {
                    "You have ${pending.size} unfinished tasks (${missed.size} overdue):\n$lines"
                }
            }
            return AiAssistantResponse(text = msg, referencedTasks = pending.take(8), speakableSummary = msg)
        }

        // 7. Weekly or Monthly activity report
        if (norm.contains("تقرير") || norm.contains("احصائ") || norm.contains("نشاطي") || norm.contains("report") || norm.contains("stats")) {
            val isMonthly = norm.contains("شهر") || norm.contains("month")
            val windowDays = if (isMonthly) 30 else 7
            val windowStart = DateUtils.addDays(nowMillis, -windowDays)
            val periodTasks = tasks.filter { it.dueAtMillis >= windowStart || (it.completedAtMillis ?: 0L) >= windowStart }
            val completed = periodTasks.count { it.isCompleted }
            val total = periodTasks.size.coerceAtLeast(1)
            val pct = (completed * 100) / total
            val periodJournals = journals.count { it.createdAtMillis >= windowStart }
            val topCat = periodTasks.groupingBy { it.categoryEnum() }.eachCount().maxByOrNull { it.value }?.key
            val msg = if (isArabicInput) {
                val periodName = if (isMonthly) "الشهري" else "الأسبوعي"
                val catLabel = topCat?.arLabel ?: "شخصي"
                "التقرير $periodName لنشاطك:\n" +
                    "• نسبة الإنجاز: $pct% ($completed من ${periodTasks.size} مهمة)\n" +
                    "• التصنيف الأكثر نشاطاً: $catLabel\n" +
                    "• عدد اليوميات المدونة: $periodJournals"
            } else {
                val periodName = if (isMonthly) "Monthly" else "Weekly"
                val catLabel = topCat?.enLabel ?: "Personal"
                "$periodName Activity Report:\n" +
                    "• Completion rate: $pct% ($completed of ${periodTasks.size} tasks)\n" +
                    "• Top category: $catLabel\n" +
                    "• Journals written: $periodJournals"
            }
            return AiAssistantResponse(text = msg, speakableSummary = msg)
        }

        // 8. Summarize or search journals
        if (norm.contains("يومي") || norm.contains("مذكر") || norm.contains("لخص") || norm.contains("journal") || norm.contains("diary") || norm.contains("summar")) {
            val searchQuery = extractJournalSearchTerm(input)
            if (searchQuery != null && !norm.contains("لخص") && !norm.contains("summar")) {
                val qNorm = BilingualLabelDictionary.normalizeArabic(searchQuery)
                val hits = journals.filter { j ->
                    BilingualLabelDictionary.normalizeArabic(j.title).contains(qNorm) ||
                        BilingualLabelDictionary.normalizeArabic(j.body).contains(qNorm) ||
                        BilingualLabelDictionary.normalizeArabic(j.notes).contains(qNorm)
                }
                val msg = if (hits.isEmpty()) {
                    if (isArabicInput) "لم أجد يوميات تحتوي على \"$searchQuery\"." else "No journal entries mention \"$searchQuery\"."
                } else {
                    val list = hits.take(5).joinToString("\n") { j ->
                        "• ${DateUtils.formatShortDate(j.createdAtMillis, if (isArabicInput) AppLanguage.AR else AppLanguage.EN)}: ${j.title}"
                    }
                    if (isArabicInput) "نتائج البحث في يومياتك (${hits.size}):\n$list" else "Journal matches (${hits.size}):\n$list"
                }
                return AiAssistantResponse(text = msg, referencedJournals = hits.take(5), speakableSummary = msg)
            }

            if (journals.isEmpty()) {
                val msg = if (isArabicInput) "لا توجد يوميات مسجلة بعد لتلخيصها." else "You don't have any journal entries yet to summarize."
                return AiAssistantResponse(text = msg, speakableSummary = msg)
            }
            val recent = journals.take(5)
            val topMood = recent.groupingBy { it.mood }.eachCount().maxByOrNull { it.value }?.key
            val highlights = recent.joinToString("\n") { j ->
                val snippet = j.body.replace('\n', ' ').take(75)
                "• ${j.mood.emoji} ${j.title}: $snippet${if (j.body.length > 75) "..." else ""}"
            }
            val msg = if (isArabicInput) {
                "ملخص أحدث ${recent.size} يوميات (المزاج الغالب: ${topMood?.arLabel ?: ""}):\n$highlights"
            } else {
                "Summary of your latest ${recent.size} journals (Dominant mood: ${topMood?.enLabel ?: ""}):\n$highlights"
            }
            return AiAssistantResponse(text = msg, referencedJournals = recent, speakableSummary = msg)
        }

        // 9. Daily tasks summary (default "what's today?" or general LLM pass)
        val todayStart = DateUtils.startOfDayMillis(nowMillis)
        val todayEnd = DateUtils.endOfDayMillis(todayStart)
        val todayTasks = tasks.filter { it.dueAtMillis in todayStart..todayEnd }
        val completedToday = todayTasks.count { it.isCompleted }
        val pendingToday = todayTasks.filter { !it.isCompleted }.sortedBy { it.dueAtMillis }

        // Optional local MediaPipe LLM refinement if loaded by user
        val llmReply = llmGenerator?.invoke(
            "User request: $input. Today tasks count: ${todayTasks.size}, pending: ${pendingToday.size}, completed: $completedToday, journals: ${journals.size}. Respond briefly in ${if (isArabicInput) "Arabic" else "English"}."
        )
        if (!llmReply.isNullOrBlank()) {
            return AiAssistantResponse(text = llmReply, referencedTasks = pendingToday.take(5), speakableSummary = llmReply)
        }

        val msg = if (isArabicInput) {
            if (norm.contains("اليوم") || norm.contains("ملخص")) {
                val nextLine = pendingToday.firstOrNull()?.let {
                    "\nالمهمة القادمة: ${it.title} الساعة ${DateUtils.formatTime(it.dueAtMillis, AppLanguage.AR)}"
                } ?: ""
                "ملخص اليوم: أنجزت $completedToday من أصل ${todayTasks.size} مهمة.$nextLine"
            } else {
                "أنا مساعد YAWMI AI المحلي (أعمل بدون إنترنت).\n" +
                    "يمكنك أن تطلب مني:\n" +
                    "• \"ذكرني يوم 27 الساعة 6 مساءً بمراجعة حساباتي\"\n" +
                    "• \"ذكرني كل يوم الساعة 5 صباحاً بصلاة الفجر\"\n" +
                    "• \"ما هي مهامي غداً؟\" أو \"رتب جدول الغد\"\n" +
                    "• \"لخص يومياتي\" أو \"أعطني تقريراً أسبوعياً\"\n" +
                    "• \"ابحث لي عن صورة فيها كلب\""
            }
        } else {
            if (norm.contains("today") || norm.contains("summary")) {
                val nextLine = pendingToday.firstOrNull()?.let {
                    "\nNext up: ${it.title} at ${DateUtils.formatTime(it.dueAtMillis, AppLanguage.EN)}"
                } ?: ""
                "Today's summary: $completedToday of ${todayTasks.size} tasks completed.$nextLine"
            } else {
                "I am your offline YAWMI AI assistant.\n" +
                    "Try asking:\n" +
                    "• \"Remind me on day 27 at 6 PM to review my finances\"\n" +
                    "• \"Remind me every day at 5 AM for Fajr prayer\"\n" +
                    "• \"What are my tasks tomorrow?\" or \"Organize tomorrow\"\n" +
                    "• \"Summarize my journals\" or \"Weekly report\"\n" +
                    "• \"Find a photo with a dog\""
            }
        }
        return AiAssistantResponse(text = msg, referencedTasks = pendingToday.take(5), speakableSummary = msg)
    }

    fun parseTaskDraft(
        input: String,
        existingTasks: List<TaskEntity>,
        nowMillis: Long = System.currentTimeMillis(),
    ): AiTaskDraft {
        val norm = BilingualLabelDictionary.normalizeArabic(input)
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }

        // Recurrence
        val recurrence = when {
            norm.contains("كل يوم") || norm.contains("يوميا") || norm.contains("every day") || norm.contains("daily") -> RecurrenceType.DAILY
            norm.contains("كل اسبوع") || norm.contains("اسبوعيا") || norm.contains("every week") || norm.contains("weekly") -> RecurrenceType.WEEKLY
            norm.contains("كل شهر") || norm.contains("شهريا") || norm.contains("every month") || norm.contains("monthly") -> RecurrenceType.MONTHLY
            norm.contains("كل سنه") || norm.contains("سنويا") || norm.contains("every year") || norm.contains("yearly") -> RecurrenceType.YEARLY
            else -> RecurrenceType.NONE
        }

        // Date parsing
        var explicitDateMatched = false
        if (norm.contains("بعد غد") || norm.contains("after tomorrow")) {
            cal.add(Calendar.DAY_OF_YEAR, 2)
            explicitDateMatched = true
        } else if (norm.contains("غد") || norm.contains("بكر") || norm.contains("tomorrow")) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
            explicitDateMatched = true
        } else {
            val dayRegex = Regex("""(?:يوم|بتاريخ|تاريخ|day)\s*(\d{1,2})""")
            val dayMatch = dayRegex.find(norm)
            if (dayMatch != null) {
                val dayNum = dayMatch.groupValues[1].toIntOrNull()?.coerceIn(1, 31)
                if (dayNum != null) {
                    val currentDay = cal.get(Calendar.DAY_OF_MONTH)
                    val maxInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                    if (dayNum < currentDay) {
                        cal.add(Calendar.MONTH, 1)
                    }
                    cal.set(Calendar.DAY_OF_MONTH, dayNum.coerceAtMost(cal.getActualMaximum(Calendar.DAY_OF_MONTH)))
                    explicitDateMatched = true
                }
            }
        }

        // Time parsing
        var hour = 9
        var minute = 0
        var timeExplicitlyFound = false

        val colonTime = Regex("""(\d{1,2}):(\d{2})\s*(صباحا|مساء|عصرا|ظهرا|فجرا|ليلا|am|pm)?""").find(norm)
        if (colonTime != null) {
            hour = colonTime.groupValues[1].toIntOrNull()?.coerceIn(0, 23) ?: 9
            minute = colonTime.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: 0
            hour = applyMeridiem(hour, colonTime.groupValues[3], norm)
            timeExplicitlyFound = true
        } else {
            val hourDigitMatch = Regex("""(?:الساعه|ساعه|الساعة|at)\s*(\d{1,2})\s*(?:و\s*(نصف|نص|ربع))?\s*(صباحا|مساء|عصرا|ظهرا|فجرا|ليلا|am|pm)?""").find(norm)
                ?: Regex("""(\d{1,2})\s*(صباحا|مساء|عصرا|ظهرا|فجرا|ليلا|am|pm)""").find(norm)
            if (hourDigitMatch != null) {
                hour = hourDigitMatch.groupValues[1].toIntOrNull()?.coerceIn(0, 23) ?: 9
                val part = hourDigitMatch.groupValues.getOrNull(2).orEmpty()
                minute = when {
                    part.contains("نصف") || part.contains("نص") -> 30
                    part.contains("ربع") -> 15
                    else -> 0
                }
                val meridiem = hourDigitMatch.groupValues.lastOrNull().orEmpty()
                hour = applyMeridiem(hour, meridiem, norm)
                timeExplicitlyFound = true
            } else {
                val wordHour = extractArabicWordHour(norm)
                if (wordHour != null) {
                    hour = applyMeridiem(wordHour, "", norm)
                    if (norm.contains("ونصف") || norm.contains("و نصف") || norm.contains("ونص")) minute = 30
                    if (norm.contains("وربع") || norm.contains("و ربع")) minute = 15
                    timeExplicitlyFound = true
                }
            }
        }

        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, minute)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)

        if (!explicitDateMatched && timeExplicitlyFound && cal.timeInMillis <= nowMillis && recurrence != RecurrenceType.NONE) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        } else if (!explicitDateMatched && cal.timeInMillis <= nowMillis) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }

        val dueAt = cal.timeInMillis
        val category = inferCategory(norm)
        val isWakeUp = norm.contains("استيقظ") || norm.contains("فجر") || norm.contains("منبه") || norm.contains("wake")
        val priority = when {
            norm.contains("عاجل") || norm.contains("فوري") || norm.contains("urgent") -> TaskPriority.URGENT
            norm.contains("مهم") || isWakeUp || norm.contains("important") -> TaskPriority.IMPORTANT
            else -> TaskPriority.NORMAL
        }
        val alertMode = when {
            isWakeUp -> AlertMode.MUSICAL_ALARM
            norm.contains("بصوت") || norm.contains("اقرا") || norm.contains("speak") -> AlertMode.SPOKEN_TTS
            else -> AlertMode.STANDARD_SOUND
        }

        val title = cleanTaskTitle(input)
        val conflicts = existingTasks.filter { !it.isCompleted }.filter { existing ->
            val diff = kotlin.math.abs(existing.dueAtMillis - dueAt)
            diff < 45 * 60_000L
        }

        return AiTaskDraft(
            title = title,
            dueAtMillis = dueAt,
            category = category,
            priority = priority,
            recurrenceType = recurrence,
            alertMode = alertMode,
            isWakeUpAlarm = isWakeUp,
            conflicts = conflicts,
        )
    }

    private fun applyMeridiem(rawHour: Int, explicit: String, fullNorm: String): Int {
        var h = rawHour
        val isPm = explicit.contains("مساء") || explicit.contains("عصر") || explicit.contains("ظهر") || explicit.contains("ليل") || explicit == "pm" ||
            (explicit.isEmpty() && (fullNorm.contains("مساء") || fullNorm.contains("عصر") || fullNorm.contains("ليل") || fullNorm.contains("pm")))
        val isAm = explicit.contains("صباح") || explicit.contains("فجر") || explicit == "am" ||
            (explicit.isEmpty() && (fullNorm.contains("صباح") || fullNorm.contains("فجر") || fullNorm.contains("am")))
        if (isPm && h in 1..11) h += 12
        if (isAm && h == 12) h = 0
        return h.coerceIn(0, 23)
    }

    private fun extractArabicWordHour(norm: String): Int? {
        val pairs = listOf(
            "الحاديه عشر" to 11, "الحادي عشر" to 11,
            "الثانيه عشر" to 12, "الثاني عشر" to 12,
            "الواحده" to 1, "الثانيه" to 2, "الثالثه" to 3, "الرابعه" to 4,
            "الخامسه" to 5, "السادسه" to 6, "السابعه" to 7, "الثامنه" to 8,
            "التاسعه" to 9, "العاشره" to 10,
        )
        return pairs.firstOrNull { norm.contains(it.first) }?.second
    }

    private fun inferCategory(norm: String): TaskCategory = when {
        norm.contains("صلاه") || norm.contains("فجر") || norm.contains("قران") || norm.contains("عباد") || norm.contains("prayer") -> TaskCategory.WORSHIP
        norm.contains("عمل") || norm.contains("اجتماع") || norm.contains("مقابله") || norm.contains("work") || norm.contains("meeting") -> TaskCategory.WORK
        norm.contains("دراسه") || norm.contains("امتحان") || norm.contains("محاضره") || norm.contains("study") -> TaskCategory.STUDY
        norm.contains("طبيب") || norm.contains("صحه") || norm.contains("دواء") || norm.contains("رياضه") || norm.contains("health") -> TaskCategory.HEALTH
        norm.contains("عائله") || norm.contains("اسره") || norm.contains("امي") || norm.contains("ابي") || norm.contains("family") -> TaskCategory.FAMILY
        norm.contains("موعد") || norm.contains("appointment") -> TaskCategory.APPOINTMENTS
        else -> TaskCategory.PERSONAL
    }

    private fun cleanTaskTitle(raw: String): String {
        var cleaned = raw
            .replace(Regex("""^(?:ذكرني|نبهني|أضف مهمة|اضف مهمة|سجل مهمة|أنشئ مهمة|انشئ مهمة|remind me to|remind me|add task|create task)\s*""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""(?:كل يوم|يومياً|يوميا|كل أسبوع|كل شهر|غداً|غدا|بكرة|اليوم|after tomorrow|tomorrow|today|every day|daily)"""), "")
            .replace(Regex("""(?:يوم|بتاريخ|day)\s*\d{1,2}""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""(?:الساعة|الساعه|at)\s*(?:\d{1,2}(?::\d{2})?|\S+)(?:\s*(?:صباحاً|صباحا|مساءً|مساء|عصراً|عصرا|ظهراً|ظهرا|فجراً|فجرا|ليلاً|ليلا|am|pm))?""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""(?:صباحاً|صباحا|مساءً|مساء|فجراً|فجرا|am|pm)""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""^(?:ب|بـ|لأستيقظ لـ|لأستيقظ|لاستيقظ|لـ|عن|to|for)\s*"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .trim('،', '.', '؟', '?', ':')
        if (cleaned.startsWith("ب") && cleaned.length > 4 && !cleaned.startsWith("بر")) {
            // Handle attached Arabic preposition "بمراجعة" -> "مراجعة"
            if (raw.contains(" ب$cleaned") || raw.contains("بمراجع") || raw.contains("بأداء") || raw.contains("بقراء")) {
                cleaned = cleaned.removePrefix("ب")
            }
        }
        return cleaned.ifBlank { raw.take(40) }
    }

    fun findScheduleConflicts(activeTasks: List<TaskEntity>): List<Pair<TaskEntity, TaskEntity>> {
        val sorted = activeTasks.sortedBy { it.dueAtMillis }
        val result = mutableListOf<Pair<TaskEntity, TaskEntity>>()
        for (i in 0 until sorted.size - 1) {
            val a = sorted[i]
            val b = sorted[i + 1]
            val aEnd = a.endAtMillis ?: (a.dueAtMillis + 30 * 60_000L)
            if (b.dueAtMillis < aEnd) {
                result += a to b
            }
        }
        return result
    }

    private fun findFreeHoursForDay(dayStartMillis: Long, tasks: List<TaskEntity>): List<Int> {
        val busyHours = tasks.map {
            Calendar.getInstance().apply { timeInMillis = it.dueAtMillis }.get(Calendar.HOUR_OF_DAY)
        }.toSet()
        return (8..21).filter { it !in busyHours }
    }

    private fun isCreateTaskIntent(norm: String): Boolean {
        val triggers = listOf("ذكرني", "نبهني", "اضف مهمه", "انشئ مهمه", "سجل مهمه", "remind me", "add task", "schedule", "create task")
        return triggers.any { norm.contains(it) }
    }

    private fun isMediaSearchIntent(norm: String): Boolean {
        val hasSearch = norm.contains("ابحث") || norm.contains("دور") || norm.contains("هات") || norm.contains("اعرض") || norm.contains("find") || norm.contains("search")
        val hasMedia = norm.contains("صور") || norm.contains("ملف") || norm.contains("فيها") || norm.contains("photo") || norm.contains("image") || norm.contains("picture") || norm.contains("file")
        return hasSearch && hasMedia
    }

    private fun extractMediaSearchTerm(raw: String): String {
        val stripped = raw
            .replace(Regex("""(?:ابحث لي عن|ابحث عن|دور على|هات|اعرض|صورة فيها|صوره فيها|صورة|صوره|ملف فيه|ملف|find me a|find a|search for|photo with|photo of|image of|picture of|file)\s*""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        return stripped.ifBlank { raw.trim() }
    }

    private fun extractJournalSearchTerm(raw: String): String? {
        val match = Regex("""(?:ابحث في يومياتي عن|في يومياتي عن|search journals for)\s+(.+)""", RegexOption.IGNORE_CASE).find(raw)
        return match?.groupValues?.getOrNull(1)?.trim()
    }
}
