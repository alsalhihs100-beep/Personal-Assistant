#!/bin/bash
set -eu
export PASS
b=$ANDROID_HOME/build-tools/35.0.0
j=$ANDROID_HOME/platforms/android-35/android.jar
d=$(mktemp -d)
trap 'rm -rf "$d"' EXIT
mkdir "$d/classes"
cp -R assets "$d/assets"
fetch_leaflet(){
 local dest="$d/assets/leaf.$1"
 if [ -n "${LEAFLET_CACHE:-}" ]; then
  cp "$LEAFLET_CACHE/leaf.$1" "$dest"
 else
  curl --retry 3 -fsSL "https://unpkg.com/leaflet@1.9.4/$2" -o "$dest"
 fi
 echo "$3  $dest" | sha256sum -c -
}
fetch_leaflet js dist/leaflet.js db49d009c841f5ca34a888c96511ae936fd9f5533e90d8b2c4d57596f4e5641a
fetch_leaflet css dist/leaflet.css a7837102824184820dfa198d1ebcd109ff6d0ff9a2672a074b9a1b4d147d04c6
fetch_leaflet license LICENSE 53e8dc25862014e4324741ca18fbe3611e11d42ef69f59f86ea8c5389647d4cb
"$b/aapt2" compile --dir res -o "$d/res.zip"
"$b/aapt2" link -I "$j" -A "$d/assets" --manifest AndroidManifest.xml -o "$d/app.apk" "$d/res.zip"
if [ -n "${ECJ:-}" ]; then
 java -jar "$ECJ" -8 -proc:none -nowarn -classpath "$j" -d "$d/classes" Main.java
else
 javac -source 8 -target 8 -classpath "$j" -d "$d/classes" Main.java
fi
"$b/d8" --min-api 26 --lib "$j" --output "$d" "$d"/classes/sa/alsalhi/mosaedi/personal/*.class
(cd "$d"; zip -q app.apk classes.dex)
"$b/zipalign" -f 4 "$d/app.apk" "$d/a.apk"
"$b/apksigner" sign --ks "$KEYSTORE" --ks-pass env:PASS --out Mosaedi.apk "$d/a.apk"
"$b/apksigner" verify Mosaedi.apk
