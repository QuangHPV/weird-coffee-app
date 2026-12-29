#!/bin/sh
# Builds the signed release APK and puts it where the Mac server hands it to the phone.
# On the phone, open Another Cup: it downloads the new build and offers to install it.
set -e
cd "$(dirname "$0")"
export JAVA_HOME="$HOME/.sdkman/candidates/java/21.0.9-tem"   # Gradle 8.14 does not run on newer JDKs
code=$(($(cat version.code) + 1))
echo "$code" > version.code
# The Farms map is the Mac page's own map: copy it in, with its styles.
web=../../desktop/console/web
if [ -d "$web" ]; then
  cp "$web/farm-map.js" "$web/world.json" "$web/shops.json" app/src/main/assets/farms/
  # The animated shelf, with the flavour colours and icons.
  cp "$web/shelf.js" "$web/shelf.css" app/src/main/assets/shelf/
  sed -n '/^const FLAVOURS = \[/,/^\];/p' "$web/index.html" > app/src/main/assets/shelf/flavours.js
  grep -E '^  (\.farm|\[data-design|@keyframes farm)' "$web/index.html" > app/src/main/assets/farms/farm.css
fi
./gradlew :app:assembleRelease -q
dest="$HOME/Library/Application Support/Another Cup/app"
mkdir -p "$dest"
cp app/build/outputs/apk/release/app-release.apk "$dest/another-cup.apk"
name=$(cat version.name)
printf '{"versionCode": %s, "versionName": "%s"}\n' "$code" "$name" > "$dest/version.json"
ls -lh "$dest/another-cup.apk"
