<div dir="rtl">

**بالعربي:** المستودع ده مخصص لتحديث تطبيق كيان. جواه ملف `version.json` بس، والتطبيق بيقراه عشان يعرف فيه نسخة أحدث ولا لأ. مفيش هنا أي كود مصدر للتطبيق.

</div>

---

# kayan-releases

Update feed for the Kayan Android app (package `com.arabicwidgetpro`).

This repository carries **no source code**. It holds only what an installed copy of the app needs in order to find out whether a newer version exists:

- `version.json` at the root - the current version code and name, the download address of the APK, and short release notes.

The app reads it as a raw file:

```
https://raw.githubusercontent.com/kayanwidgets/kayan-releases/main/version.json
```

`apkUrl` stays empty until a release is published, and the file is updated together with each release.
