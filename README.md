# ⚡ VoltFair — ميزان الكهرباء

تطبيق أندرويد هندسي متكامل يعمل **100% دون إنترنت** (بدون إعلانات وبدون أذونات شبكة)، مصمم لحساب فاقد الكهرباء في العدادات الفرعية والكوابل، وتوزيع الفواتير الأسبوعية بعدالة فيزيائية، ومعايرة العدادات الميكانيكية مقابل الإلكترونية.

A production-grade, 100% offline Android engineering application built with **Kotlin**, **Jetpack Compose (Material 3)**, **MVVM + Clean Architecture**, **Room**, and **DataStore** for calculating sub-meter electrical losses, dynamic cable resistance & voltage drop, fair quadratic weekly bill splitting, and live meter calibration.

---

## ✨ الميزات الرئيسية | Key Features

1. **الحاسبة الهندسية (Loss & Cable Calculator):**
   - تبديل فوري بين الإدخال بالكيلوواط (`kWh`) أو بالمبلغ (`شيكل`).
   - حساب ديناميكي لمقاومة السلك ذهاباً وإياباً ($R$)، وهبوط الجهد ($\Delta V$)، والجهد الواصل للعداد الفرعي ($V_{\text{sub}}$).
   - تحذير تلقائي عند انخفاض الجهد عن `155 V` (خطر انطفاء شاشة العداد الإلكتروني وتوقفه عن العد) وتحذير الحمل الحراري للسلك.
   - عرض المعادلة التربيعية الحية $y = a x^2 + c$ مع تفصيل خطوة بخطوة، ورسم بياني حي بـ Compose Canvas يقارن العداد الإلكتروني بالميكانيكي، وسيناريوهات "ماذا لو؟" للتوفير الأسبوعي.
2. **المقاسمة العادلة والفواتير (Fair Weekly Bill Splitter):**
   - قراءة العداد الرئيسي والمشتركين الفرعيين مع ترحيل القراءات تلقائياً للأسبوع التالي عبر **Room Database**.
   - توزيع عادل لفاقد الأسلاك بالطريقة **التربيعية الفيزيائية ($E_i^2 \cdot R_i$)** أو **التناسبية الخطية ($E_i$)** بحيث يطابق المجموع فاتورة الرئيسي 100%.
   - مشاركة فاتورة واتساب منسقة ومهذبة بضغطة زر واحدة.
3. **مختبر المعايرة الحي (Live Meter Calibration Lab):**
   - حساب النسبة الصحيحة الدقيقة عبر القاسم المشترك الأكبر (مثال: `1600 imp/kWh` مقابل `360 r/kWh` يعطي `9 لفات = 40 ومضة = 0.025 kWh`).
   - عدّاد لمسي كبير + مؤقت مدمج لحساب القدرة الحية بالواط ونسبة الخطأ وشارة القبول/الرفض ($\pm 2\%$).
   - وضع مقارنة القراءة قبل وبعد للعدادين الرئيسي والفرعي.
4. **السجل والنسخ الاحتياطي والإعدادات (History, Backup & Settings):**
   - أرشيف كامل للدورات الأسبوعية وسجلات المعايرة ومقارنة الفاقد الفعلي بالفاقد النظري.
   - تصدير واستيراد نسخة احتياطية بصيغة `JSON` دون إنترنت عبر Storage Access Framework.
   - دعم كامل للغة العربية (RTL) افتراضياً مع خيار التبديل الفوري للإنجليزية (LTR).

---

## 📐 المعادلات الفيزيائية | Physics Formulas

- **مقاومة الكابل (ذهاب + إياب):**
  $$R = \frac{2 \cdot \rho \cdot L}{A} + R_{\text{joints}}$$
- **الاستهلاك الذاتي للعداد:**
  $$E_{\text{meter}} = \frac{P_m \cdot T}{1000}$$
- **فاقد الحرارة في الأسلاك:**
  $$E_{\text{wire}} = k \cdot \frac{1000 \cdot E^2 \cdot R}{T \cdot V^2}$$
- **تكلفة الفاقد الأسبوعي:**
  $$C_{\text{loss}} = S \cdot (E_{\text{meter}} + E_{\text{wire}})$$
- **المعادلة التربيعية المبسطة:**
  $$y = a x^2 + c$$

---

## 🚀 تحميل أو بناء ملف APK عبر GitHub Actions

المستودع مجهز بمسار CI/CD تلقائي في [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml):

1. عند أي `push` إلى فرع `main` أو تشغيل يدوي عبر **Actions → Build VoltFair APK → Run workflow**:
   - يتم تشغيل اختبارات الوحدة (`gradle testDebugUnitTest`).
   - يتم بناء ملف Release APK مضغوط بـ R8 (`gradle assembleRelease`).
   - يمكنك تحميل ملف `VoltFair-release.apk` مباشرة من قسم **Artifacts** باسم `VoltFair-APK`.
2. لإصدار نسخة رسمية في **GitHub Releases**:
   ```bash
   git tag v1.0.0
   git push origin v1.0.0
   ```
3. لتوقيع ملف APK بمفتاحك الخاص (اختياري — في حال عدم إضافته يتم التوقيع تلقائياً بمفتاح debug لضمان نجاح البناء دائماً)، أضف هذه الأسرار في **Settings → Secrets and variables → Actions**:
   - `SIGNING_KEYSTORE_BASE64`
   - `SIGNING_KEY_ALIAS`
   - `SIGNING_STORE_PASSWORD`
   - `SIGNING_KEY_PASSWORD`
