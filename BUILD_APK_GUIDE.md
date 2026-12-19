# دليل إنشاء ملف APK لتطبيق «يومي – YWMI» بضغطة زر من GitHub

تمت إضافة ملف البناء التلقائي الجاهز في المسار:
`.github/workflows/build-apk.yml`

## خطوات إنشاء APK وتحميله (دون الحاجة لـ Android Studio)

1. افتح مستودع المشروع على **GitHub**.
2. انتقل إلى تبويب **Actions** في الأعلى.
3. من القائمة الجانبية اختر **Build YWMI APK**.
4. اضغط زر **Run workflow** ثم اضغط **Run workflow** باللون الأخضر.
5. انتظر بضع دقائق حتى تظهر علامة الصح الخضراء (✅).
6. لتحميل ملف APK:
   - من نفس صفحة التشغيل، انزل إلى قسم **Artifacts** وحمّل **`YWMI-Android-APK`**.
   - أو من تبويب **Releases** ستجد الإصدار جاهزاً وبداخله ملف **`YWMI-v1.0-installable.apk`** للتحميل المباشر على هاتفك.

## ما يقوم به ملف البناء تلقائياً لمنع الأخطاء

- تثبيت **Java 21 (Temurin)** المتوافق تماماً مع Gradle 9.3.1 وAGP 9.1.1.
- تثبيت **Android SDK Platform 37.0** و**Platform 36** و**Build-Tools 37.0.0** مع قبول التراخيص تلقائياً لمنع أخطاء تعارض الـ SDK.
- إنشاء ملف `.env` من `.env.example` تلقائياً إن لم يكن موجوداً.
- استعادة أو توليد ملف `debug.keystore` تلقائياً حتى لا يفشل التوقيع.
- العمل سواءً وُجد ملف `gradlew` / `gradle-wrapper.jar` أم لا.
- تشغيل اختبارات Robolectric والتحقق من سلامة القرآن الكريم (١١٤ سورة / ٦٢٣٦ آية) ومواقيت الصلاة والتقويم الهجري.
- فحص ملف APK الناتج باستخدام `unzip -tq` و`apksigner verify` و`aapt2 dump badging` للتأكد من سلامته وقابليته للتثبيت.

## اختياري: توقيع نسخة Release رسمية لنشرها على Google Play

إذا أردت إنتاج `YWMI-v1.0-release.apk` موقّعة بمفتاحك الخاص، أضف هذه الأسرار في مستودعك عبر **Settings → Secrets and variables → Actions**:
- `KEYSTORE_BASE64`: محتوى ملف `.jks` بعد تحويله إلى Base64.
- `STORE_PASSWORD`: كلمة مرور الـ keystore.
- `KEY_PASSWORD`: كلمة مرور المفتاح (`keyAlias = "upload"`).

*(عند عدم إضافتها سيُنشئ لك Workflow ملف `YWMI-v1.0-installable.apk` الجاهز للتثبيت المباشر على جميع هواتف Android دون أي مشاكل).*
