name: Build APK
on:
  push:
  workflow_dispatch:

env:
  ANDROID_HOME: /usr/local/lib/android/sdk
  ANDROID_SDK_ROOT: /usr/local/lib/android/sdk

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { distribution: temurin, java-version: '17' }
      - uses: gradle/actions/setup-gradle@v4
        with: { gradle-version: '8.9' }
      - name: Ensure SDK platform 35
        run: |
          MGR=$(find "$ANDROID_HOME" -type f -name sdkmanager 2>/dev/null | head -1)
          echo "sdkmanager: $MGR"
          if [ -n "$MGR" ]; then
            mkdir -p "$ANDROID_HOME/licenses"
            printf "\n24333f8a63b6825ea9c5514f83c2829b004d1fee\n" > "$ANDROID_HOME/licenses/android-sdk-license"
            "$MGR" --install "platforms;android-35" "build-tools;35.0.0" > /dev/null 2>&1 || true
          fi
          echo "--- platforms present ---"
          ls "$ANDROID_HOME/platforms" || true
      - name: Build
        run: gradle assembleRelease --no-daemon --stacktrace
      - uses: actions/upload-artifact@v4
        with:
          name: KMStream-apk
          path: app/build/outputs/apk/release/*.apk
