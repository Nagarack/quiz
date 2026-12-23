#!/bin/sh
# Ubuntu : apt install aapt apksigner dalvik-exchange zipalign libandroid-23-java openjdk-21-jdk
# Usage : CLE=chemin.keystore MDP=motdepasse ./construire.sh
set -e
cd "$(dirname "$0")"; J=/usr/lib/android-sdk/platforms/android-23/android.jar; O=$(mktemp -d)
aapt package -f -m -J "$O" -M AndroidManifest.xml -S res -A assets -I "$J" -F "$O/base.apk"
mkdir "$O/cls"; javac -nowarn -source 8 -target 8 -bootclasspath "$J" -encoding UTF-8 -d "$O/cls" src/fr/nagarack/quiz/*.java
dalvik-exchange --dex --min-sdk-version=24 --output="$O/classes.dex" "$O/cls"
(cd "$O" && aapt add base.apk classes.dex >/dev/null)
zipalign -f -p 4 "$O/base.apk" "$O/aligne.apk"
apksigner sign --ks "$CLE" --ks-pass env:MDP --min-sdk-version 24 --out ../quiz.apk "$O/aligne.apk"
rm -rf "$O"
