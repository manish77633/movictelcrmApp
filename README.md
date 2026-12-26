# Movictel CRM Android

Install [Movictel-CRM.apk](./Movictel-CRM.apk) on Android 7 or later. The app opens the live Movictel CRM inside an Android WebView and uses the same login and data as the website.

To build on Windows, install JDK 17, Android SDK Platform 34 and Android SDK Build Tools 34.0.0. Run:

```powershell
.\build.ps1 -SdkRoot 'C:\path\to\android-sdk' -JavaHome 'C:\path\to\jdk-17'
```

The build script uses a local signing key stored outside the repository.
