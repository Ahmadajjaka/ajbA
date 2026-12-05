package com.example.core.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

@Immutable
interface YawmiStrings {
    val appName: String
    val appTagline: String
    val splashSubtitle: String
    val splashCredit: String
    val skipSplash: String

    // Auth & Security
    val createAccountTitle: String
    val createAccountSubtitle: String
    val loginTitle: String
    val loginSubtitle: String
    val usernameLabel: String
    val passwordLabel: String
    val confirmPasswordLabel: String
    val recoveryQuestionLabel: String
    val recoveryAnswerLabel: String
    val signInBtn: String
    val createAccountBtn: String
    val forgotPasswordBtn: String
    val recoverTitle: String
    val newPasswordLabel: String
    val resetPasswordBtn: String
    val showPasswordDesc: String
    val hidePasswordDesc: String
    val errEmptyUsername: String
    val errShortPassword: String
    val errPasswordMismatch: String
    val errInvalidCredentials: String
    val errRecoveryFailed: String
    val errRecoveryEmpty: String
    val passwordUpdatedMsg: String
    val lockAppNow: String

    // Navigation
    val navDashboard: String
    val navCalendar: String
    val navTasks: String
    val navJournals: String
    val navAi: String
    val navAssistantHub: String
    val navSearch: String
    val navAnalytics: String
    val navSettings: String

    // Dashboard
    val greetingMorning: String
    val greetingAfternoon: String
    val greetingEvening: String
    val whatOnTodayTitle: String
    val completedLabel: String
    val remainingLabel: String
    val closestAppointment: String
    val noUpcomingAppointment: String
    val journalsSummaryTitle: String
    val todayRemindersTitle: String
    val quickAddTask: String
    val quickNewJournal: String
    val dailyProgressTitle: String
    val noTasksToday: String
    val hijriToggleLabel: String

    // Tasks
    val tasksScreenTitle: String
    val tabActive: String
    val tabMissed: String
    val tabRecurring: String
    val tabHistory: String
    val newTaskTitle: String
    val editTaskTitle: String
    val taskTitleLabel: String
    val taskDescLabel: String
    val taskDateLabel: String
    val taskStartTimeLabel: String
    val taskEndTimeLabel: String
    val taskEndTimeOptional: String
    val taskPriorityLabel: String
    val taskCategoryLabel: String
    val taskColorLabel: String
    val taskAlertModeLabel: String
    val taskRecurrenceLabel: String
    val taskOffsetsLabel: String
    val taskVibrateLabel: String
    val taskRepeatUntilAckLabel: String
    val taskWakeUpAlarmLabel: String
    val taskNotesLabel: String
    val taskAttachmentsLabel: String
    val saveTaskBtn: String
    val deleteTaskBtn: String
    val rescheduleBtn: String
    val snoozeBtn: String
    val markDoneBtn: String
    val reopenTaskBtn: String
    val pickRingtoneBtn: String
    val defaultRingtoneName: String
    val attachPhotoBtn: String
    val attachFileBtn: String
    val emptyTasksHint: String
    val emptyMissedHint: String

    // Calendar
    val calendarTitle: String
    val calMonth: String
    val calWeek: String
    val calDay: String
    val calYear: String
    val tasksOnDateTitle: String
    val journalsOnDateTitle: String
    val addTaskForDay: String
    val tapHourHint: String

    // Journals
    val journalsTitle: String
    val newJournalTitle: String
    val editJournalTitle: String
    val journalTitleLabel: String
    val journalBodyLabel: String
    val journalMoodLabel: String
    val journalNotesLabel: String
    val saveJournalBtn: String
    val deleteJournalBtn: String
    val searchJournalsHint: String
    val archiveByMonth: String
    val emptyJournalsHint: String
    val privacyProtectedLabel: String

    // AI & Assistant Hub
    val aiTitle: String
    val aiSubtitle: String
    val aiInputHint: String
    val aiSendBtn: String
    val aiTabChat: String
    val aiTabMyAssistant: String
    val aiTabModels: String
    val aiTabMediaSearch: String
    val aiConfirmCreateTitle: String
    val aiConfirmSaveBtn: String
    val aiDiscardBtn: String
    val aiConflictDetected: String
    val aiNoConflicts: String
    val assistantNowTitle: String
    val assistantNextTitle: String
    val assistantRemainingTitle: String
    val assistantOverdueTitle: String
    val assistantUnconfirmedTitle: String
    val assistantSmartSummaryTitle: String
    val assistantTomorrowTitle: String
    val speakBriefingBtn: String
    val stopSpeakingBtn: String
    val mediaIndexTitle: String
    val mediaScanGalleryBtn: String
    val mediaImportFolderBtn: String
    val mediaImportFileBtn: String
    val mediaSearchHint: String
    val mediaIndexingProgress: String
    val mediaPermissionPrompt: String
    val modelManagerTitle: String
    val deviceRamLabel: String
    val freeStorageLabel: String
    val addCustomModelUrlBtn: String
    val customModelUrlTitle: String
    val customModelNameLabel: String
    val customModelUrlLabel: String
    val customModelInvalidUrlErr: String
    val downloadModelBtn: String
    val downloadingLabel: String
    val cancelDownloadBtn: String
    val activateModelBtn: String
    val deleteModelBtn: String
    val deleteModelConfirmTitle: String
    val deleteModelConfirmDesc: String
    val builtinAlwaysReadyLabel: String
    val lowRamWarningLabel: String
    val insufficientStorageMsg: String
    val activeModelLabel: String
    val hfTokenBtn: String
    val hfTokenDialogTitle: String
    val hfTokenFieldLabel: String
    val hfTokenHelperDesc: String
    val hfTokenSaveBtn: String
    val hfTokenClearBtn: String
    val hfTokenAuthErrorHint: String

    // Search & Analytics
    val searchAllTitle: String
    val searchHint: String
    val filterAll: String
    val filterCompleted: String
    val filterPending: String
    val analyticsTitle: String
    val dailyRateLabel: String
    val weeklyRateLabel: String
    val monthlyRateLabel: String
    val topCategoryLabel: String
    val totalJournalsLabel: String
    val periodComparisonLabel: String

    // Settings
    val settingsTitle: String
    val languageLabel: String
    val themeModeLabel: String
    val themeDark: String
    val themeLight: String
    val themeSystem: String
    val hijriDisplaySetting: String
    val notificationsPrivacyLabel: String
    val notificationsPrivacyDesc: String
    val quietHoursLabel: String
    val quietHoursWakeupOverride: String
    val defaultVibrateLabel: String
    val exactAlarmStatusLabel: String
    val grantExactAlarmBtn: String
    val grantNotifPermBtn: String
    val autoLockLabel: String
    val changePasswordTitle: String
    val currentPasswordLabel: String
    val exportBackupBtn: String
    val importBackupBtn: String
    val wipeAllDataBtn: String
    val wipeConfirmTitle: String
    val wipeConfirmDesc: String
    val confirmBtn: String
    val cancelBtn: String
    val backupPassphraseLabel: String
    val backupSuccessMsg: String
    val restoreSuccessMsg: String
    val backupFailedMsg: String

    // Sound Studio, Voice Library, Themes & Time Sync
    val navSoundStudio: String
    val soundStudioTitle: String
    val soundSplashSection: String
    val soundWelcomeSection: String
    val soundAlertSection: String
    val soundVoiceSection: String
    val enableSplashMusicLabel: String
    val enableDailyWelcomeLabel: String
    val importAudioBtn: String
    val previewPlayBtn: String
    val previewStopBtn: String
    val splashVolumeLabel: String
    val welcomeVolumeLabel: String
    val alertVolumeLabel: String
    val aiVoiceVolumeLabel: String
    val categoryAlertsTitle: String
    val periodWelcomeTitle: String
    val voiceLibraryLabel: String
    val speechStyleLabel: String
    val voiceRateLabel: String
    val voicePitchLabel: String
    val testVoiceBtn: String
    val deviceVoicesLabel: String
    val themesSectionTitle: String
    val themeScheduleLabel: String
    val dayThemeLabel: String
    val nightThemeLabel: String
    val dayStartHourLabel: String
    val nightStartHourLabel: String
    val useSunLocationBtn: String
    val timeFormatLabel: String
    val timezoneRuleLabel: String
    val periodHoursTitle: String
    val timezoneBadgePrefix: String
    val companionBriefingTitle: String

    // Phase 3: Phone Alarm, Duration & Simplified UI
    val alertDurationLabel: String
    val defaultAlertDurationLabel: String
    val useDefaultDurationLabel: String
    val alarmRingLiveBadge: String
    val alarmRingDismissBtn: String
    val alarmRingSnooze5: String
    val alarmRingSnooze10: String
    val alarmRingSnooze15: String
    val alarmRingContinuousHint: String
    val advancedSettingsTitle: String
    val advancedSettingsDesc: String
    val moreOptionsTitle: String
    val fullScreenAlarmPermBtn: String
    val quickControlsTitle: String
    val moreToolsTitle: String
}

object ArabicStrings : YawmiStrings {
    override val appName = "YAWMI | يومي"
    override val appTagline = "كل يوم له خطة، وكل لحظة لها موعد."
    override val splashSubtitle = "كل يوم يبدأ بخطة جديدة"
    override val splashCredit = "ميسم حاج حمدو"
    override val skipSplash = "تخطي"

    override val createAccountTitle = "إنشاء خزنتك الشخصية"
    override val createAccountSubtitle = "حساب محلي مشفر بالكامل — لا يغادر هاتفك أبداً"
    override val loginTitle = "أهلاً بعودتك إلى يومي"
    override val loginSubtitle = "أدخل بياناتك لفتح مهامك ويومياتك المحمية"
    override val usernameLabel = "اسم المستخدم"
    override val passwordLabel = "كلمة المرور"
    override val confirmPasswordLabel = "تأكيد كلمة المرور"
    override val recoveryQuestionLabel = "سؤال الاستعادة المحلي (مثلاً: اسم مدينتك؟)"
    override val recoveryAnswerLabel = "إجابة الاستعادة"
    override val signInBtn = "تسجيل الدخول"
    override val createAccountBtn = "إنشاء الحساب والمباشرة"
    override val forgotPasswordBtn = "نسيت كلمة المرور؟ استعادة محلية"
    override val recoverTitle = "استعادة الحساب محلياً"
    override val newPasswordLabel = "كلمة المرور الجديدة"
    override val resetPasswordBtn = "تحديث كلمة المرور"
    override val showPasswordDesc = "إظهار كلمة المرور"
    override val hidePasswordDesc = "إخفاء كلمة المرور"
    override val errEmptyUsername = "يرجى إدخال اسم المستخدم"
    override val errShortPassword = "يجب أن تتكون كلمة المرور من 6 أحرف على الأقل"
    override val errPasswordMismatch = "كلمتا المرور غير متطابقتين"
    override val errInvalidCredentials = "اسم المستخدم أو كلمة المرور غير صحيحة"
    override val errRecoveryFailed = "إجابة الاستعادة غير مطابقة"
    override val errRecoveryEmpty = "يرجى إدخال سؤال وإجابة الاستعادة لحفظ حسابك"
    override val passwordUpdatedMsg = "تم تحديث كلمة المرور بنجاح"
    override val lockAppNow = "قفل التطبيق"

    override val navDashboard = "الرئيسية"
    override val navCalendar = "التقويم"
    override val navTasks = "المهام"
    override val navJournals = "اليوميات"
    override val navAi = "مساعد AI"
    override val navAssistantHub = "مساعدي"
    override val navSearch = "البحث"
    override val navAnalytics = "الإحصائيات"
    override val navSettings = "الإعدادات"

    override val greetingMorning = "صباح الخير"
    override val greetingAfternoon = "طاب يومك"
    override val greetingEvening = "مساء الخير"
    override val whatOnTodayTitle = "ماذا لديك اليوم؟"
    override val completedLabel = "المكتملة"
    override val remainingLabel = "المتبقية"
    override val closestAppointment = "أقرب موعد قادم"
    override val noUpcomingAppointment = "لا توجد مواعيد قادمة الآن"
    override val journalsSummaryTitle = "ملخص اليوميات"
    override val todayRemindersTitle = "تذكيرات اليوم"
    override val quickAddTask = "مهمة سريعة"
    override val quickNewJournal = "يومية جديدة"
    override val dailyProgressTitle = "تقدم إنجاز اليوم"
    override val noTasksToday = "يومك هادئ — أضف مهمتك الأولى أو اسأل YAWMI AI"
    override val hijriToggleLabel = "التاريخ الهجري"

    override val tasksScreenTitle = "إدارة المهام الذكية"
    override val tabActive = "النشطة"
    override val tabMissed = "مهام فائتة"
    override val tabRecurring = "المتكررة"
    override val tabHistory = "السجل"
    override val newTaskTitle = "إنشاء مهمة جديدة"
    override val editTaskTitle = "تعديل المهمة"
    override val taskTitleLabel = "عنوان المهمة"
    override val taskDescLabel = "وصف المهمة"
    override val taskDateLabel = "التاريخ"
    override val taskStartTimeLabel = "ساعة التنفيذ"
    override val taskEndTimeLabel = "وقت الانتهاء (اختياري)"
    override val taskEndTimeOptional = "بدون وقت انتهاء"
    override val taskPriorityLabel = "الأولوية"
    override val taskCategoryLabel = "التصنيف"
    override val taskColorLabel = "لون المهمة"
    override val taskAlertModeLabel = "نوع وصوت التذكير"
    override val taskRecurrenceLabel = "التكرار"
    override val taskOffsetsLabel = "تنبيهات متعددة للمهمة"
    override val taskVibrateLabel = "تفعيل الاهتزاز"
    override val taskRepeatUntilAckLabel = "تكرار التنبيه حتى الاستجابة"
    override val taskWakeUpAlarmLabel = "منبه استيقاظ (يتجاوز وضع الهدوء)"
    override val taskNotesLabel = "ملاحظات إضافية"
    override val taskAttachmentsLabel = "صور وملفات مرفقة"
    override val saveTaskBtn = "حفظ المهمة"
    override val deleteTaskBtn = "حذف"
    override val rescheduleBtn = "إعادة جدولة"
    override val snoozeBtn = "تأجيل"
    override val markDoneBtn = "إتمام"
    override val reopenTaskBtn = "إعادة فتح"
    override val pickRingtoneBtn = "نغمة من الهاتف"
    override val defaultRingtoneName = "نغمة يومي الافتراضية"
    override val attachPhotoBtn = "إرفاق صورة"
    override val attachFileBtn = "إرفاق ملف"
    override val emptyTasksHint = "لا توجد مهام في هذا القسم حالياً"
    override val emptyMissedHint = "ممتاز! لا توجد مهام فائتة"

    override val calendarTitle = "التقويم الذكي"
    override val calMonth = "شهري"
    override val calWeek = "أسبوعي"
    override val calDay = "يومي"
    override val calYear = "سنوي"
    override val tasksOnDateTitle = "مهام هذا اليوم"
    override val journalsOnDateTitle = "يوميات هذا اليوم"
    override val addTaskForDay = "إضافة مهمة لهذا اليوم"
    override val tapHourHint = "اضغط على أي ساعة لإضافة مهمة مباشرة"

    override val journalsTitle = "يومياتي الخاصة"
    override val newJournalTitle = "تدوين يومية جديدة"
    override val editJournalTitle = "تعديل اليومية"
    override val journalTitleLabel = "عنوان اليومية"
    override val journalBodyLabel = "اكتب تفاصيل يومك وأفكارك وخططك بحرية..."
    override val journalMoodLabel = "مزاج اليوم"
    override val journalNotesLabel = "ملاحظات سريعة"
    override val saveJournalBtn = "حفظ مشفراً"
    override val deleteJournalBtn = "حذف اليومية"
    override val searchJournalsHint = "ابحث داخل اليوميات المشفرة..."
    override val archiveByMonth = "الأرشيف الشهري والسنوي"
    override val emptyJournalsHint = "ابدأ تدوين أول صفحة من يومياتك المحمية"
    override val privacyProtectedLabel = "مشفرة محلياً بـ Keystore"

    override val aiTitle = "YAWMI AI المحلي"
    override val aiSubtitle = "يعمل 100% على هاتفك دون إنترنت"
    override val aiInputHint = "اكتب أمراً مثل: ذكرني يوم 27 الساعة 6 مساءً بمراجعة حساباتي..."
    override val aiSendBtn = "إرسال"
    override val aiTabChat = "المحادثة"
    override val aiTabMyAssistant = "مساعدي"
    override val aiTabModels = "النماذج"
    override val aiTabMediaSearch = "بحث الصور والملفات"
    override val aiConfirmCreateTitle = "تأكيد إنشاء المهمة"
    override val aiConfirmSaveBtn = "تأكيد وحفظ"
    override val aiDiscardBtn = "إلغاء"
    override val aiConflictDetected = "تنبيه: يوجد تعارض زمني مع:"
    override val aiNoConflicts = "الوقت متاح دون تعارض"
    override val assistantNowTitle = "ماذا يجب أن أفعل الآن؟"
    override val assistantNextTitle = "المهمة التالية"
    override val assistantRemainingTitle = "ما بقي من مهام اليوم"
    override val assistantOverdueTitle = "المهام المتأخرة"
    override val assistantUnconfirmedTitle = "مهام بانتظار تأكيد الإنجاز"
    override val assistantSmartSummaryTitle = "الملخص الذكي لليوم"
    override val assistantTomorrowTitle = "اقتراحات تنظيم الغد"
    override val speakBriefingBtn = "قراءة الملخص صوتياً"
    override val stopSpeakingBtn = "إيقاف الصوت"
    override val mediaIndexTitle = "باحث الصور والملفات الذكي (بدون إنترنت)"
    override val mediaScanGalleryBtn = "فهرسة صور الهاتف"
    override val mediaImportFolderBtn = "فهرسة مجلد (SAF)"
    override val mediaImportFileBtn = "حفظ ملف/صورة بالخزنة"
    override val mediaSearchHint = "مثلاً: كلب، فاتورة، سيارة، مستند..."
    override val mediaIndexingProgress = "جاري تحليل الصور محلياً بـ ML Kit..."
    override val mediaPermissionPrompt = "امنح إذن الصور لفهرسة معرض الهاتف محلياً أو استخدم منتقي الملفات الآمن."
    override val modelManagerTitle = "متجر وإدارة النماذج المحلية"
    override val deviceRamLabel = "الذاكرة (RAM)"
    override val freeStorageLabel = "التخزين المتاح"
    override val addCustomModelUrlBtn = "إضافة نموذج برابط مباشر"
    override val customModelUrlTitle = "إضافة نموذج للتحميل المباشر"
    override val customModelNameLabel = "اسم النموذج"
    override val customModelUrlLabel = "رابط التحميل المباشر (https://...)"
    override val customModelInvalidUrlErr = "أدخل رابط تحميل مباشر صحيح يبدأ بـ https:// أو http://"
    override val downloadModelBtn = "تحميل مباشر"
    override val downloadingLabel = "جاري التحميل..."
    override val cancelDownloadBtn = "إلغاء التحميل"
    override val activateModelBtn = "تفعيل النموذج"
    override val deleteModelBtn = "حذف النموذج"
    override val deleteModelConfirmTitle = "حذف النموذج المحلي؟"
    override val deleteModelConfirmDesc = "سيتم حذف ملف النموذج من الهاتف لتوفير مساحة التخزين."
    override val builtinAlwaysReadyLabel = "مدمج وجاهز دائماً"
    override val lowRamWarningLabel = "يحتاج ذاكرة RAM أكبر من المتوفرة"
    override val insufficientStorageMsg = "مساحة التخزين غير كافية لتحميل هذا النموذج"
    override val activeModelLabel = "المحرك النشط ✓"
    override val hfTokenBtn = "رمز Hugging Face (اختياري)"
    override val hfTokenDialogTitle = "رمز الوصول من Hugging Face"
    override val hfTokenFieldLabel = "رمز الوصول (hf_...)"
    override val hfTokenHelperDesc = "يُستخدم فقط عند تحميل نماذج محمية (مثل Gemma 4 إذا تطلب تفويضاً)، ويُحفظ محلياً على جهازك."
    override val hfTokenSaveBtn = "حفظ الرمز"
    override val hfTokenClearBtn = "مسح الرمز"
    override val hfTokenAuthErrorHint = "يتطلب المستودع رمز وصول من Hugging Face (401/403). أضف الرمز ثم أعد التحميل."

    override val searchAllTitle = "البحث والأرشيف الشامل"
    override val searchHint = "ابحث في المهام، اليوميات، الملاحظات، والملفات..."
    override val filterAll = "الكل"
    override val filterCompleted = "المكتملة"
    override val filterPending = "غير المكتملة"
    override val analyticsTitle = "التقارير والإحصائيات"
    override val dailyRateLabel = "إنجاز اليوم"
    override val weeklyRateLabel = "إنجاز الأسبوع"
    override val monthlyRateLabel = "إنجاز الشهر"
    override val topCategoryLabel = "أكثر تصنيف"
    override val totalJournalsLabel = "إجمالي اليوميات"
    override val periodComparisonLabel = "مقارنة الأسبوع الحالي بالسابق"

    override val settingsTitle = "الإعدادات والأمان"
    override val languageLabel = "لغة التطبيق"
    override val themeModeLabel = "المظهر"
    override val themeDark = "الوضع الليلي"
    override val themeLight = "الوضع النهاري"
    override val themeSystem = "تلقائي"
    override val hijriDisplaySetting = "إظهار التاريخ الهجري"
    override val notificationsPrivacyLabel = "وضع خصوصية الإشعارات"
    override val notificationsPrivacyDesc = "إخفاء تفاصيل اليوميات والمهام على شاشة القفل"
    override val quietHoursLabel = "ساعات الهدوء والنوم"
    override val quietHoursWakeupOverride = "السماح بمرور منبهات الاستيقاظ المهمة (مثل الفجر)"
    override val defaultVibrateLabel = "الاهتزاز الافتراضي"
    override val exactAlarmStatusLabel = "حالة التنبيهات الدقيقة"
    override val grantExactAlarmBtn = "تفعيل التنبيهات الدقيقة"
    override val grantNotifPermBtn = "منح إذن الإشعارات"
    override val autoLockLabel = "القفل التلقائي عند الخمول"
    override val changePasswordTitle = "تغيير كلمة المرور"
    override val currentPasswordLabel = "كلمة المرور الحالية"
    override val exportBackupBtn = "تصدير نسخة احتياطية مشفرة"
    override val importBackupBtn = "استيراد نسخة احتياطية"
    override val wipeAllDataBtn = "حذف جميع البيانات"
    override val wipeConfirmTitle = "تأكيد مسح جميع البيانات"
    override val wipeConfirmDesc = "سيتم حذف المهام واليوميات والملفات والحساب المحلي نهائياً ولا يمكن التراجع."
    override val confirmBtn = "تأكيد"
    override val cancelBtn = "إلغاء"
    override val backupPassphraseLabel = "كلمة سر النسخة المشفرة"
    override val backupSuccessMsg = "تم حفظ النسخة الاحتياطية المشفرة بنجاح"
    override val restoreSuccessMsg = "تمت استعادة البيانات وإعادة جدولة التذكيرات"
    override val backupFailedMsg = "تعذر إتمام العملية — تحقق من كلمة السر أو الملف"

    override val navSoundStudio = "الأصوات"
    override val soundStudioTitle = "استوديو الأصوات | Sound Studio"
    override val soundSplashSection = "موسيقى شاشة الافتتاح (Splash)"
    override val soundWelcomeSection = "موسيقى الترحيب اليومي حسب الوقت"
    override val soundAlertSection = "أصوات التذكيرات والمنبهات"
    override val soundVoiceSection = "مكتبة أصوات YAWMI AI Voice"
    override val enableSplashMusicLabel = "تشغيل موسيقى الترحيب عند فتح التطبيق فقط"
    override val enableDailyWelcomeLabel = "تفعيل نغمة ترحيبية لطيفة عند دخول الرئيسية"
    override val importAudioBtn = "استيراد مقطع صوتي (MP3 / M4A / WAV)"
    override val previewPlayBtn = "معاينة الصوت"
    override val previewStopBtn = "إيقاف"
    override val splashVolumeLabel = "مستوى صوت الافتتاحية"
    override val welcomeVolumeLabel = "مستوى صوت الترحيب"
    override val alertVolumeLabel = "مستوى صوت التنبيهات"
    override val aiVoiceVolumeLabel = "مستوى صوت الذكاء الاصطناعي"
    override val categoryAlertsTitle = "تخصيص نغمة لكل تصنيف"
    override val periodWelcomeTitle = "موسيقى حسب فترات اليوم"
    override val voiceLibraryLabel = "مكتبة الأصوات الذكية"
    override val speechStyleLabel = "أسلوب التحدث"
    override val voiceRateLabel = "سرعة النطق"
    override val voicePitchLabel = "حدة الصوت"
    override val testVoiceBtn = "تجربة الصوت الآن"
    override val deviceVoicesLabel = "أصوات الهاتف المتوفرة (محلية)"
    override val themesSectionTitle = "الثيمات الذكية (7 أنماط فاخرة)"
    override val themeScheduleLabel = "نظام التبديل التلقائي"
    override val dayThemeLabel = "ثيم النهار"
    override val nightThemeLabel = "ثيم الليل"
    override val dayStartHourLabel = "بداية النهار"
    override val nightStartHourLabel = "بداية الليل"
    override val useSunLocationBtn = "تحديد موقعي التقريبي لحساب الشروق والغروب"
    override val timeFormatLabel = "تنسيق الساعة التلقائي"
    override val timezoneRuleLabel = "سلوك المواعيد عند السفر وتغير المنطقة الزمنية"
    override val periodHoursTitle = "ساعات بداية فترات التحية الذكية"
    override val timezoneBadgePrefix = "التوقيت المحلي:"
    override val companionBriefingTitle = "رفيقك الذكي YAWMI"

    override val alertDurationLabel = "مدة التنبيه وبقاء الموسيقى"
    override val defaultAlertDurationLabel = "المدة الافتراضية للمنبه والموسيقى"
    override val useDefaultDurationLabel = "الافتراضي"
    override val alarmRingLiveBadge = "منبه YAWMI"
    override val alarmRingDismissBtn = "إيقاف المنبه"
    override val alarmRingSnooze5 = "غفوة 5 د"
    override val alarmRingSnooze10 = "غفوة 10 د"
    override val alarmRingSnooze15 = "غفوة 15 د"
    override val alarmRingContinuousHint = "يعمل بصوت عالٍ حتى الإيقاف"
    override val advancedSettingsTitle = "الإعدادات المتقدمة"
    override val advancedSettingsDesc = "الثيمات الذكية، أوقات الفترات، ساعات الهدوء، والنسخ الاحتياطي"
    override val moreOptionsTitle = "خيارات إضافية (التكرار، المرفقات، النغمة)"
    override val fullScreenAlarmPermBtn = "تفعيل منبه الشاشة الكاملة فوق القفل"
    override val quickControlsTitle = "التحكم السريع"
    override val moreToolsTitle = "المزيد"
}

object EnglishStrings : YawmiStrings {
    override val appName = "YAWMI | يومي"
    override val appTagline = "Every day has a plan, and every moment has an appointment."
    override val splashSubtitle = "Every day begins with a new plan"
    override val splashCredit = "Maisam Haj Hamdo"
    override val skipSplash = "Skip"

    override val createAccountTitle = "Create Your Private Vault"
    override val createAccountSubtitle = "100% local encrypted account — never leaves your device"
    override val loginTitle = "Welcome Back to YAWMI"
    override val loginSubtitle = "Unlock your protected tasks and private journals"
    override val usernameLabel = "Username"
    override val passwordLabel = "Password"
    override val confirmPasswordLabel = "Confirm Password"
    override val recoveryQuestionLabel = "Local Recovery Question (e.g., Birth city?)"
    override val recoveryAnswerLabel = "Recovery Answer"
    override val signInBtn = "Sign In"
    override val createAccountBtn = "Create Account & Enter"
    override val forgotPasswordBtn = "Forgot password? Local recovery"
    override val recoverTitle = "Offline Account Recovery"
    override val newPasswordLabel = "New Password"
    override val resetPasswordBtn = "Update Password"
    override val showPasswordDesc = "Show password"
    override val hidePasswordDesc = "Hide password"
    override val errEmptyUsername = "Please enter a username"
    override val errShortPassword = "Password must be at least 6 characters"
    override val errPasswordMismatch = "Passwords do not match"
    override val errInvalidCredentials = "Invalid username or password"
    override val errRecoveryFailed = "Recovery answer does not match"
    override val errRecoveryEmpty = "Please set a recovery question and answer"
    override val passwordUpdatedMsg = "Password updated successfully"
    override val lockAppNow = "Lock App"

    override val navDashboard = "Home"
    override val navCalendar = "Calendar"
    override val navTasks = "Tasks"
    override val navJournals = "Journals"
    override val navAi = "YAWMI AI"
    override val navAssistantHub = "Assistant"
    override val navSearch = "Search"
    override val navAnalytics = "Insights"
    override val navSettings = "Settings"

    override val greetingMorning = "Good Morning"
    override val greetingAfternoon = "Good Afternoon"
    override val greetingEvening = "Good Evening"
    override val whatOnTodayTitle = "What's on your plate today?"
    override val completedLabel = "Completed"
    override val remainingLabel = "Remaining"
    override val closestAppointment = "Next Appointment"
    override val noUpcomingAppointment = "No upcoming appointments right now"
    override val journalsSummaryTitle = "Journal Snapshot"
    override val todayRemindersTitle = "Today's Reminders"
    override val quickAddTask = "Quick Task"
    override val quickNewJournal = "New Journal"
    override val dailyProgressTitle = "Today's Completion"
    override val noTasksToday = "Calm day ahead — add a task or ask YAWMI AI"
    override val hijriToggleLabel = "Hijri Date"

    override val tasksScreenTitle = "Smart Task Planner"
    override val tabActive = "Active"
    override val tabMissed = "Missed"
    override val tabRecurring = "Recurring"
    override val tabHistory = "History"
    override val newTaskTitle = "New Smart Task"
    override val editTaskTitle = "Edit Task"
    override val taskTitleLabel = "Task Title"
    override val taskDescLabel = "Description"
    override val taskDateLabel = "Date"
    override val taskStartTimeLabel = "Start Time"
    override val taskEndTimeLabel = "End Time (Optional)"
    override val taskEndTimeOptional = "No end time"
    override val taskPriorityLabel = "Priority"
    override val taskCategoryLabel = "Category"
    override val taskColorLabel = "Accent Color"
    override val taskAlertModeLabel = "Reminder Alert & Voice"
    override val taskRecurrenceLabel = "Recurrence"
    override val taskOffsetsLabel = "Multiple Reminder Alerts"
    override val taskVibrateLabel = "Enable Vibration"
    override val taskRepeatUntilAckLabel = "Repeat until acknowledged"
    override val taskWakeUpAlarmLabel = "Wake-Up Alarm (Bypasses Quiet Hours)"
    override val taskNotesLabel = "Additional Notes"
    override val taskAttachmentsLabel = "Attached Photos & Files"
    override val saveTaskBtn = "Save Task"
    override val deleteTaskBtn = "Delete"
    override val rescheduleBtn = "Reschedule"
    override val snoozeBtn = "Snooze"
    override val markDoneBtn = "Complete"
    override val reopenTaskBtn = "Reopen"
    override val pickRingtoneBtn = "Phone Ringtone"
    override val defaultRingtoneName = "YAWMI Default Chime"
    override val attachPhotoBtn = "Attach Photo"
    override val attachFileBtn = "Attach File"
    override val emptyTasksHint = "No tasks in this section yet"
    override val emptyMissedHint = "Great! No missed tasks"

    override val calendarTitle = "Smart Calendar"
    override val calMonth = "Month"
    override val calWeek = "Week"
    override val calDay = "Day"
    override val calYear = "Year"
    override val tasksOnDateTitle = "Tasks on this date"
    override val journalsOnDateTitle = "Journals on this date"
    override val addTaskForDay = "Add Task to This Day"
    override val tapHourHint = "Tap any hour slot to schedule a task"

    override val journalsTitle = "Private Journals"
    override val newJournalTitle = "New Journal Entry"
    override val editJournalTitle = "Edit Journal Entry"
    override val journalTitleLabel = "Entry Title"
    override val journalBodyLabel = "Write your thoughts, memories, and future plans freely..."
    override val journalMoodLabel = "Mood"
    override val journalNotesLabel = "Side Notes"
    override val saveJournalBtn = "Save Encrypted"
    override val deleteJournalBtn = "Delete Entry"
    override val searchJournalsHint = "Search encrypted journals..."
    override val archiveByMonth = "Monthly & Yearly Archive"
    override val emptyJournalsHint = "Write your first encrypted personal journal entry"
    override val privacyProtectedLabel = "Encrypted via Keystore"

    override val aiTitle = "Local YAWMI AI"
    override val aiSubtitle = "Runs 100% offline on your device"
    override val aiInputHint = "Try: Remind me on day 27 at 6 PM to review finances..."
    override val aiSendBtn = "Send"
    override val aiTabChat = "AI Chat"
    override val aiTabMyAssistant = "My Assistant"
    override val aiTabModels = "Models"
    override val aiTabMediaSearch = "Photo & File Search"
    override val aiConfirmCreateTitle = "Confirm Extracted Task"
    override val aiConfirmSaveBtn = "Confirm & Save"
    override val aiDiscardBtn = "Cancel"
    override val aiConflictDetected = "Time conflict detected with:"
    override val aiNoConflicts = "Time slot is clear"
    override val assistantNowTitle = "What should I do right now?"
    override val assistantNextTitle = "Next Up"
    override val assistantRemainingTitle = "Remaining Today"
    override val assistantOverdueTitle = "Overdue Tasks"
    override val assistantUnconfirmedTitle = "Unconfirmed Tasks"
    override val assistantSmartSummaryTitle = "Smart Daily Briefing"
    override val assistantTomorrowTitle = "Tomorrow Schedule Suggestions"
    override val speakBriefingBtn = "Speak Briefing Aloud"
    override val stopSpeakingBtn = "Stop Voice"
    override val mediaIndexTitle = "Offline Photo & File Semantic Search"
    override val mediaScanGalleryBtn = "Index Phone Photos"
    override val mediaImportFolderBtn = "Index Folder (SAF)"
    override val mediaImportFileBtn = "Save File to Vault"
    override val mediaSearchHint = "e.g., dog, receipt, car, document..."
    override val mediaIndexingProgress = "Analyzing photos locally with ML Kit..."
    override val mediaPermissionPrompt = "Grant photo access to index gallery images locally, or use SAF picker."
    override val modelManagerTitle = "AI Models & Direct Downloads"
    override val deviceRamLabel = "Device RAM"
    override val freeStorageLabel = "Free Storage"
    override val addCustomModelUrlBtn = "Add Model via URL"
    override val customModelUrlTitle = "Add Model for Direct Download"
    override val customModelNameLabel = "Model Name"
    override val customModelUrlLabel = "Direct Download URL (https://...)"
    override val customModelInvalidUrlErr = "Enter a valid http:// or https:// download URL"
    override val downloadModelBtn = "Download"
    override val downloadingLabel = "Downloading..."
    override val cancelDownloadBtn = "Cancel"
    override val activateModelBtn = "Activate"
    override val deleteModelBtn = "Delete"
    override val deleteModelConfirmTitle = "Delete Downloaded Model?"
    override val deleteModelConfirmDesc = "Removes the downloaded model file from your phone to free storage."
    override val builtinAlwaysReadyLabel = "Built-in & Always Ready"
    override val lowRamWarningLabel = "Requires more RAM than available"
    override val insufficientStorageMsg = "Not enough free storage to download this model"
    override val activeModelLabel = "Active Engine ✓"
    override val hfTokenBtn = "Hugging Face Token (Optional)"
    override val hfTokenDialogTitle = "Hugging Face Access Token"
    override val hfTokenFieldLabel = "Access Token (hf_...)"
    override val hfTokenHelperDesc = "Used only when downloading gated models (such as Gemma 4 if required) and stored locally on your device."
    override val hfTokenSaveBtn = "Save Token"
    override val hfTokenClearBtn = "Clear Token"
    override val hfTokenAuthErrorHint = "Repository requires a Hugging Face token (401/403). Add your token and retry."

    override val searchAllTitle = "Search & Archive"
    override val searchHint = "Search tasks, journals, notes, and files..."
    override val filterAll = "All"
    override val filterCompleted = "Completed"
    override val filterPending = "Pending"
    override val analyticsTitle = "Reports & Insights"
    override val dailyRateLabel = "Today"
    override val weeklyRateLabel = "This Week"
    override val monthlyRateLabel = "This Month"
    override val topCategoryLabel = "Top Category"
    override val totalJournalsLabel = "Journal Entries"
    override val periodComparisonLabel = "This Week vs Last Week"

    override val settingsTitle = "Settings & Privacy"
    override val languageLabel = "Language"
    override val themeModeLabel = "Appearance"
    override val themeDark = "Night Mode"
    override val themeLight = "Day Mode"
    override val themeSystem = "System"
    override val hijriDisplaySetting = "Show Hijri Calendar Date"
    override val notificationsPrivacyLabel = "Notification Privacy Mode"
    override val notificationsPrivacyDesc = "Hide journal and private task details on lock screen"
    override val quietHoursLabel = "Quiet / Sleep Hours"
    override val quietHoursWakeupOverride = "Keep wake-up alarms active during quiet hours"
    override val defaultVibrateLabel = "Default Vibration"
    override val exactAlarmStatusLabel = "Exact Alarm Permission"
    override val grantExactAlarmBtn = "Enable Exact Alarms"
    override val grantNotifPermBtn = "Grant Notification Permission"
    override val autoLockLabel = "Auto-Lock Timeout"
    override val changePasswordTitle = "Change Password"
    override val currentPasswordLabel = "Current Password"
    override val exportBackupBtn = "Export Encrypted Backup"
    override val importBackupBtn = "Import Encrypted Backup"
    override val wipeAllDataBtn = "Delete All Local Data"
    override val wipeConfirmTitle = "Confirm Data Wipe"
    override val wipeConfirmDesc = "All tasks, encrypted journals, files, and your local account will be permanently deleted."
    override val confirmBtn = "Confirm"
    override val cancelBtn = "Cancel"
    override val backupPassphraseLabel = "Backup Encryption Passphrase"
    override val backupSuccessMsg = "Encrypted backup exported successfully"
    override val restoreSuccessMsg = "Backup restored & alarms rescheduled"
    override val backupFailedMsg = "Operation failed — check passphrase or file"

    override val navSoundStudio = "Sounds"
    override val soundStudioTitle = "Sound Studio | استوديو الأصوات"
    override val soundSplashSection = "Splash Screen Welcome Music"
    override val soundWelcomeSection = "Daily Time-of-Day Welcome Audio"
    override val soundAlertSection = "Alert & Reminder Chimes"
    override val soundVoiceSection = "YAWMI AI Voice Library"
    override val enableSplashMusicLabel = "Play welcome music on app launch only"
    override val enableDailyWelcomeLabel = "Enable gentle welcome chime on Home"
    override val importAudioBtn = "Import Audio File (MP3 / M4A / WAV)"
    override val previewPlayBtn = "Preview"
    override val previewStopBtn = "Stop"
    override val splashVolumeLabel = "Splash Music Volume"
    override val welcomeVolumeLabel = "Daily Welcome Volume"
    override val alertVolumeLabel = "Alerts Volume"
    override val aiVoiceVolumeLabel = "AI Voice Volume"
    override val categoryAlertsTitle = "Custom Sound per Task Category"
    override val periodWelcomeTitle = "Music by Time of Day"
    override val voiceLibraryLabel = "AI Voice Profiles"
    override val speechStyleLabel = "Speech Style"
    override val voiceRateLabel = "Speech Rate"
    override val voicePitchLabel = "Voice Pitch"
    override val testVoiceBtn = "Test Voice Now"
    override val deviceVoicesLabel = "Available Device Voices (Offline-first)"
    override val themesSectionTitle = "Luxury Themes (7 Palettes)"
    override val themeScheduleLabel = "Auto-Switch Mode"
    override val dayThemeLabel = "Day Theme"
    override val nightThemeLabel = "Night Theme"
    override val dayStartHourLabel = "Day Starts"
    override val nightStartHourLabel = "Night Starts"
    override val useSunLocationBtn = "Use Approximate Location for Sunrise / Sunset"
    override val timeFormatLabel = "Automatic Clock Format"
    override val timezoneRuleLabel = "Travel Timezone Behavior"
    override val periodHoursTitle = "Smart Greeting Period Start Hours"
    override val timezoneBadgePrefix = "Local Timezone:"
    override val companionBriefingTitle = "YAWMI Companion"

    override val alertDurationLabel = "Alert & Music Duration"
    override val defaultAlertDurationLabel = "Default Alarm & Music Duration"
    override val useDefaultDurationLabel = "Default"
    override val alarmRingLiveBadge = "YAWMI ALARM"
    override val alarmRingDismissBtn = "Stop Alarm"
    override val alarmRingSnooze5 = "Snooze 5m"
    override val alarmRingSnooze10 = "Snooze 10m"
    override val alarmRingSnooze15 = "Snooze 15m"
    override val alarmRingContinuousHint = "Rings loudly until dismissed"
    override val advancedSettingsTitle = "Advanced Settings"
    override val advancedSettingsDesc = "Smart themes, day periods, quiet hours & encrypted backup"
    override val moreOptionsTitle = "More Options (Repeat, Notes, Attachments)"
    override val fullScreenAlarmPermBtn = "Enable Full-Screen Lock-Screen Alarm"
    override val quickControlsTitle = "Quick Controls"
    override val moreToolsTitle = "More"
}

val LocalAppStrings = staticCompositionLocalOf<YawmiStrings> { ArabicStrings }
