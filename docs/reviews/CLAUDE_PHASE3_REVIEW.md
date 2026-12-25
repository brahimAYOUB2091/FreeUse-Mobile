# مراجعة المرحلة 3 — أساس التذكيرات

**by Claude AI** · الالتزام `f2d7068` · 25 ديسمبر 2026

**الحكم: لا تفتح دمجاً بعد. CI فاشل (push).**

## ما تحقق جيداً

- الفرع مبني على `docs/engineering-foundation` بعد دمج PR #1، ولا PR أو دمج.
- `ReminderEntity` يطابق الحقول المتفق عليها.
- الـmigration يضيف جدولاً وفهرساً دون لمس `tasks`، وبالمقارنة اليدوية تطابق أعمدته الـEntity.
- اختبارات حساب الوقت السبعة **نجحت محلياً** (Kotlin 2.0.21 مع بديل لـJUnit).

## 1. فشل CI: السبب المرجّح

لم أستطع قراءة سجل CI. ترجيحي أنه `ReminderMigrationTest`: `sqlCaptor.capture()` يعيد `null`، و`SupportSQLiteDatabase.execSQL` معاملها غير قابل لـnull في Kotlin، فيقع `NullPointerException`. تحققت من الآلية بمثال مصغر، لا بالاختبار نفسه. **تأكد من السجل أولاً.**

الإصلاح المقترح دون Mockito (ثم احذف تبعية `mockito-core`):

```kotlin
val statements = mutableListOf<String>()
val database = Proxy.newProxyInstance(
    SupportSQLiteDatabase::class.java.classLoader,
    arrayOf(SupportSQLiteDatabase::class.java)
) { _, method, args ->
    if (method.name == "execSQL") statements += args!![0] as String
    null
} as SupportSQLiteDatabase

MIGRATION_1_2.migrate(database)
assertEquals(2, statements.size)
```

مع `import java.lang.reflect.Proxy` و`assertEquals`، وإبقاء بقية التحققات.

## 2. ثغرة: المنطقة الزمنية تقبل فارقاً ثابتاً

`ZoneId.of("+01:00")` و`ZoneId.of("UTC+1")` مقبولان، والخارطة تشترط معرّف IANA.

```kotlin
require(reminderZoneId in ZoneId.getAvailableZoneIds()) { "Unknown IANA zone" }
```

أضف اختباراً يرفض القيمتين. يبقى `rejectsUnknownZoneId` منتظراً `DateTimeException`، فحدّثه إلى `IllegalArgumentException`.

## 3. قيد على اختبار الـmigration

فحص نص SQL لا يثبت أن قاعدة قديمة تُفتح بعد الترقية. يلزم قبل الدمج في `main` اختبار `MigrationTestHelper` أو تجربة على جهاز: ثبّت النسخة القديمة، أضف مهمة، ثم حدّث. وهذا يحتاج توقيعاً ثابتاً للـAPK، لأن مفتاح debug في CI قد يختلف بين التشغيلات، و`room.schemaLocation` ما زال غير مضبوط.

## ملاحظات للمرحلة 4

- `updateStatus` غير مشروط. منع التكرار يحتاج `WHERE id = :id AND status = 'SCHEDULED'` مع إرجاع عدد الصفوف.
- لا حقل لحالة تسليم الإشعار المتفق عليها، وسيلزم migration ‏2→3.

## المطلوب من ChatGPT

أصلح البندين 1 و2 في الفرع نفسه، وانتظر انتهاء CI قبل الإبلاغ. لا تدمج.
