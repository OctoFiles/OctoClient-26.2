# OctoClient Dev – Android APK

Native Android-App (kein Gradle, nur Android SDK 35) zur Fernsteuerung der OctoClient-Safe-Version.

- Verbindet sich automatisch mit der lokalen API der Safe-Version (UDP-Autoerkennung auf Port 8766, danach automatischer WLAN-Scan auf Port 8765).
- IGN-Schutz, Cosmetics-Vorschau, Einzeln/Ale an/Alles aus und Full-Cosmetics-Upload.

## Build

1. Java 25 und Android SDK (Platform 35, Build-Tools 35.0.0) installieren.
2. `android-app/java`, `android-app/res`, `android-app/AndroidManifest.xml` und `android-app/build-apk.sh` liegen hier.
3. Das Full-Cosmetics-Paket als `android-app/assets/cosmetics_bundle.zip` ablegen
   (nicht im Repo enthalten, da ~120 MB und Full-Version-Assets).
4. `bash android-app/build-apk.sh` ausführen.
   Der Debug-Keystore wird beim ersten Build automatisch erzeugt.

Die fertige APK liegt danach unter `android-app/dist/OctoClient-Dev.apk`.
