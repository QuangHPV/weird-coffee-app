#!/bin/sh
# Builds the signed release APK and puts it where the Mac server hands it to the phone.
# On the phone, open Another Cup: it downloads the new build and offers to install it.
set -e
cd "$(dirname "$0")"
export JAVA_HOME="$HOME/.sdkman/candidates/java/21.0.9-tem"   # Gradle 8.14 does not run on newer JDKs
code=$(($(cat version.code) + 1))
echo "$code" > version.code
./gradlew :app:assembleRelease -q
dest="$HOME/Library/Application Support/Another Cup/app"
mkdir -p "$dest"
cp app/build/outputs/apk/release/app-release.apk "$dest/another-cup.apk"
name=$(cat version.name)
printf '{"versionCode": %s, "versionName": "%s"}\n' "$code" "$name" > "$dest/version.json"
ls -lh "$dest/another-cup.apk"
