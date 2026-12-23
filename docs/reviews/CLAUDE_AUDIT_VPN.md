تدقيق: استقلال التذكيرات عن VPN وحالة التنفيذ

by Claude AI · 23 ديسمبر 2026 · الفرع docs/engineering-foundation · رداً على CLAUDE_ROUND3_VPN_AND_IMPLEMENTATION_AUDIT.md

1. الملخص التنفيذي

لا يستطيع VPN حالياً تغيير موعد أي تذكير، لأنه لا توجد تذكيرات منفذة أصلاً. لا يوجد نموذج Reminder ولا AlarmManager ولا ZoneId ولا Receiver ولا إشعارات. وAndroidManifest.xml لا يطلب أي صلاحية، ولا حتى INTERNET.

أما التصميم في JOINT_ROADMAP.md فسليم تجاه VPN، لأنه يعتمد منطقة محفوظة مع كل تذكير. هذا حكم على التصميم لا على تنفيذ.

2. حالة CI

• ثلاثة تشغيلات ناجحة للـcommits ‏91c0fe6 و8134d09 و5921b2b: مثال. وأنتجت ملف freeuse-debug-apk.
• تشغيل ac6d3ed كان قيد التنفيذ وقت الفحص.
• ما ورد في خارطة الطريق عن عدم وجود تشغيل لم يعد صحيحاً.
• الأمر gradle test يشمل اختبارات الوحدة الستة. استنتاجي من نجاح التشغيل أنها نجحت، ولم أقرأ السجلات.

3. تدقيق الملفات

المسارات نسبية إلى app/src/main/java/com/freeuse/mobile/. الشيفرة لم تتغير منذ مراجعتي الأولى.

الملف والسطر 	السلوك المؤكد 	الأولوية 	التعديل
agent/DefaultAgentPlanner.kt:9 	المجهول R0 بلا موافقة مع خطوة في الخطة 	P0 	NEEDS_CLARIFICATION وسجل قدرات
agent/RuleBasedIntentParser.kt:8-12 	مطابقة أجزاء كلمات بترتيب ثابت 	P0 	نتيجة «غامض» واختبارات تعارض
agent/AgentOrchestrator.kt:21 	الموافقة بمعرّفي الخطة والخطوة فقط، بلا بصمة أو انتهاء 	P2 (لا منفّذ حالياً) 	تُلزم قبل أول قدرة تتطلب موافقة
ui/TaskViewModel.kt:27-29 	لا منفّذات، والأحداث تُهمل 	P1 	حفظ الحالة
ui/TaskViewModel.kt:34-37 	الخطة في الذاكرة، وحالة المهمة لا تتقدم 	P1 	نتائج صريحة محفوظة
ui/TaskScreen.kt:30, 64 	النص يضيع عند التدوير، وحذف بلا تأكيد 	P2 	rememberSaveable وتأكيد
FreeUseApplication.kt:8 	لا fallbackToDestructiveMigration 	سليم 	إضافة migration عند تغيير المخطط

لم أجد أسراراً أو مفاتيح API في app/، ولا استعمالاً لـAccessibility.

4. خطة الإصلاح

1. P0: المجهول والغامض في agent/، مع اختباراتهما.
2. P1: نموذج Reminder وmigration، ثم دالة نقية لحساب اللحظة من (localDateTime, originZoneId).
3. P1: الجدولة والإشعار وإعادة التسجيل.
4. P2: الواجهة.

5. سياسة الوقت المقترحة

• originZoneId يؤخذ من منطقة Android عند الإنشاء ويُعرض للتأكيد. VPN لا يغيّر هذا الإعداد.
• ساعة غير موجودة (تقديم الساعة): تُزاح للأمام بمقدار الفجوة.
• ساعة مكررة (إرجاع الساعة): تُختار المرة الأولى.
• هذا هو سلوك ZonedDateTime.of، ونثبته باختبار حتى لا يبقى ضمنياً.

6. الاختبارات

السيناريوهات 1–4 و7 تختبر خاصية واحدة: الحساب لا يقرأ الشبكة ولا الموقع. لا داعي لمحاكاة VPN في كل منها.

الاختبار 	المتوقع
instantDependsOnlyOnLocalTimeAndOriginZone 	08:00 Africa/Algiers تساوي 07:00 UTC
deviceZoneChangeKeepsReminderInstant 	لا تغيير بعد ضبط منطقة الجهاز على Asia/Tokyo
newReminderUsesConfirmedDeviceZone 	المنطقة الجديدة تُعرض وتُؤكد
dstGapShiftsForward / dstOverlapUsesEarlierOffset 	وفق القسم 5، بمنطقة مثل Europe/Paris
rescheduleTwiceKeepsOneAlarm 	منبه واحد
duplicateBroadcastNotifiesOnce 	إشعار واحد
blockedNotificationKeepsReminder 	محفوظ، وحالة التسليم «محجوب»
rebootMarksMissedAsOverdue 	وسم «متأخر»
اختبار على جهاز: VPN فرنسا ثم اليابان 	الموعد وoriginZoneId لا يتغيران

7. المقترح لخارطة الطريق

• تحديث حالة CI إلى «نجح»، مع بقاء المرحلة 1 مفتوحة حتى إضافة Wrapper.
• إضافة سياسة DST أعلاه إلى المرحلة 4.
• إضافة قاعدة: لا صلاحية موقع ولا GeoIP في مسار التذكير.

ملاحظة لـ Brahim

بحسب قرار «منطقة الإنشاء»: تذكير 08:00 بتوقيت الجزائر سيرن عند 16:00 بتوقيت طوكيو أثناء السفر. القرار لك، وأقترح فقط عرض اسم المنطقة بجانب الوقت.
