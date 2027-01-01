# بصمتي — Basmati Android

مشروع Android أصلي لإدارة الموظفين، مع تسجيل الحساب بالبريد الإلكتروني وإدارة قائمة الموظفين عبر Supabase.

## الحالة الحالية
- إنشاء حساب بالبريد الإلكتروني وكلمة المرور مع اسم مستخدم في metadata.
- تسجيل الدخول بالبريد الإلكتروني وكلمة المرور.
- إضافة الموظفين وعرضهم من جدول employees.
- GitHub Actions لبناء APK تجريبي.

## إعداد مفتاح Supabase
افتح `app/build.gradle.kts` واستبدل النص `PUT_SUPABASE_PUBLISHABLE_KEY_HERE` بمفتاح Publishable الخاص بمشروع Supabase. لا تضع مفتاح service_role في التطبيق أو GitHub. أبقِ RLS مفعلاً.

## قيود مهمة
- تسجيل الدخول باسم المستخدم يحتاج Edge Function أو endpoint خادمي آمن؛ لا يجوز كشف service_role key داخل التطبيق.
- قارئ Futronic FS80H غير مدمج بعد. نحتاج SDK الرسمي وملفات Android المتوافقة من Futronic، ثم اختبار USB permissions وقراءة البصمة ومطابقتها على Android 15.
- لا يسجل هذا الإصدار الحضور والانصراف بالبصمة بعد، ولا يصلح للاستخدام الإنتاجي قبل دمج القارئ واختبار قواعد الحضور.

## بناء APK من GitHub
بعد رفع الملفات إلى الفرع main، افتح تبويب Actions. شغّل Build Android APK أو انتظر انتهاء البناء التلقائي، ثم نزّل artifact باسم `basmati-debug-apk`.
