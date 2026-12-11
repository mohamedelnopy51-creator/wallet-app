# تطبيق المحفظة

أول تطبيق أندرويد لمحمد. شاشة واحدة بتقرا الرصيد من ملف `app/src/main/assets/balance.json`
وتعرضه، وفيه زرار "تحديث" بيقرا الملف تاني.

## الملفات المهمة

| الملف | بيعمل إيه |
| --- | --- |
| `app/src/main/java/com/example/wallet/MainActivity.java` | كود الشاشة |
| `app/src/main/res/layout/activity_main.xml` | شكل الشاشة |
| `app/src/main/assets/balance.json` | الرصيد |
| `.github/workflows/build.yml` | بيبني الـ APK على سيرفرات جيت هاب |

## إزاي تطلع APK

1. افتح تاب **Actions** في الريبو.
2. اختار آخر تشغيل اسمه "Build APK".
3. تحت في **Artifacts** نزّل `wallet-debug-apk`.
4. فك الضغط، هتلاقي `app-debug.apk`. انقله للموبايل وثبّته (لازم تسمح بالتثبيت من مصدر غير معروف).
