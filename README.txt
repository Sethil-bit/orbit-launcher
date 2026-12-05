ORBIT LAUNCHER - build steps
1. Install Android Studio (free). File > Open > select this OrbitLauncher folder.
2. Wait for Gradle sync (needs internet, first time takes a few minutes).
3. Enable USB debugging on the phone, connect it, press the green Run button.
   (or Build > Build APK(s), copy app-debug.apk to the phone and install it)
4. Press Home on the phone > choose "Orbit" > "Always".
   Switch back: Settings > Apps > Choose default apps > Home app.
Usage: swipe up = app drawer, long-press app = pin/unpin in dock, gear = GTA VI theme toggle.

NO ANDROID STUDIO? Build online:
1. Create a new GitHub repo, upload ALL files of this folder (including the hidden .github folder).
2. Repo > Actions tab > "Build APK" > wait ~5 min.
3. Open the finished run > Artifacts > download OrbitLauncher-apk, unzip, install app-debug.apk on the phone.
