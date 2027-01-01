#!/bin/bash
set -eu
export PASS
b=$ANDROID_HOME/build-tools/35.0.0
j=$ANDROID_HOME/platforms/android-35/android.jar
d=$(mktemp -d)
trap 'rm -rf "$d"' EXIT
mkdir "$d/classes"
"$b/aapt2" compile --dir res -o "$d/res.zip"
"$b/aapt2" link -I "$j" -A assets --manifest AndroidManifest.xml -o "$d/app.apk" "$d/res.zip"
if [ -n "${ECJ:-}" ]; then
 java -jar "$ECJ" -8 -proc:none -nowarn -bootclasspath "$j" -d "$d/classes" Main.java
else
 javac -source 8 -target 8 -bootclasspath "$j" -d "$d/classes" Main.java
fi
"$b/d8" --min-api 26 --lib "$j" --output "$d" "$d"/classes/sa/alsalhi/mosaedi/personal/*.class
(cd "$d"; zip -q app.apk classes.dex)
"$b/zipalign" -f 4 "$d/app.apk" "$d/a.apk"
"$b/apksigner" sign --ks "$KEYSTORE" --ks-pass env:PASS --out Mosaedi.apk "$d/a.apk"
"$b/apksigner" verify Mosaedi.apk
