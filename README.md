# مساعدي
تطبيق أندرويد عربي للفواتير والتذكيرات. تُحفظ البيانات على الجهاز. الدخول محلي دون حساب. حذف التطبيق أو مسح بياناته يحذف السجلات والصور.
## البناء
Use Android SDK platform 35, build tools 35.0.0 and JDK 17+. Set ANDROID_HOME, KEYSTORE (PKCS12, alias mosaedi), PASS (keystore password), then run bash build.sh. Keep signing files outside Git. Increment versionCode and versionName in AndroidManifest.xml for every update and reuse the original key and package.
