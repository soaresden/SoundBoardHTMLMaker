#!/bin/bash
# ============================================================
# Build de l'APK "Loup Garou by Denis" — sans Android Studio.
# Prérequis (Linux) :
#   - JDK 11+  (javac, keytool)
#   - SDK minimal : build-tools 30.0.3 + android.jar (API 34)
#     export BT=/chemin/build-tools-30.0.3   (aapt, d8, zipalign, apksigner)
#     export AJ=/chemin/android-34/android.jar
#   - node (pour générer roles/index.json)
# Usage :  ./build-apk.sh
# Sortie :  android/LoupGarou.apk  (copié aussi à la racine du jeu)
# ============================================================
set -e
HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(dirname "$HERE")"          # dossier "Loup Garou by Denis"
BUILD="${BUILD_DIR:-/tmp/lg-apk-build}"   # répertoire de travail (hors du dossier du jeu)
BT="${BT:?export BT=/chemin/vers/build-tools}"
AJ="${AJ:?export AJ=/chemin/vers/android.jar}"

echo "== [1/6] Assets (www) =="
rm -rf "$BUILD"
mkdir -p "$BUILD/assets/www" "$BUILD/obj" "$BUILD/dex"
# Index des rôles à jour (remplace ce que faisait server.js au démarrage)
node "$ROOT/gamemaster/generate-roles-index.js"
# Copie du jeu, sans le superflu (serveur, batch, archives, projet android)
rsync -a "$ROOT/" "$BUILD/assets/www/" \
  --exclude android --exclude _archive --exclude docs \
  --exclude start.bat --exclude sw.js --exclude README.md \
  --exclude gamemaster/server.js --exclude gamemaster/node_modules \
  --exclude '*.apk'
du -sh "$BUILD/assets/www"

echo "== [2/6] Icône =="
[ -f "$HERE/res/mipmap/ic_launcher.png" ] || python3 "$HERE/make-icon.py"

echo "== [3/6] Compilation Java =="
find "$HERE/src" -name '*.java' -printf '"%p"\n' > "$BUILD/sources.txt"
javac -source 8 -target 8 -cp "$AJ" -d "$BUILD/obj" @"$BUILD/sources.txt" 2> >(grep -v 'bootstrap class path\|options is deprecated\|warning' >&2 || true)
(cd "$BUILD/obj" && "$BT/d8" --release --lib "$AJ" --output "$BUILD/dex" $(find . -name '*.class'))

echo "== [4/6] Empaquetage =="
"$BT/aapt" package -f \
  -M "$HERE/AndroidManifest.xml" \
  -S "$HERE/res" \
  -A "$BUILD/assets" \
  -I "$AJ" \
  -F "$BUILD/unsigned.apk"
(cd "$BUILD/dex" && "$BT/aapt" add ../unsigned.apk classes.dex > /dev/null)

echo "== [5/6] Alignement + signature =="
"$BT/zipalign" -f 4 "$BUILD/unsigned.apk" "$BUILD/aligned.apk"
KS="$HERE/loupgarou.keystore"
# Mot de passe de la clé : variable LG_KS_PASS, sinon fichier local keystore.pass
# (ignoré par git — ne jamais l'écrire dans ce script, le dépôt est public).
KS_PASS="${LG_KS_PASS:-$(cat "$HERE/keystore.pass" 2>/dev/null | tr -d '\r\n')}"
if [ -z "$KS_PASS" ]; then
  echo "ERREUR : mot de passe de la clé introuvable."
  echo "  -> export LG_KS_PASS=...   ou   écris-le dans android/keystore.pass"
  exit 1
fi
export KS_PASS
if [ ! -f "$KS" ]; then
  keytool -genkeypair -keystore "$KS" -alias loupgarou -keyalg RSA -keysize 2048 \
    -validity 10000 -storepass "$KS_PASS" -keypass "$KS_PASS" \
    -dname "CN=Denis, OU=LoupGarou, O=Denis, C=FR"
fi
"$BT/apksigner" sign --ks "$KS" --ks-pass env:KS_PASS --key-pass env:KS_PASS \
  --min-sdk-version 24 --out "$HERE/LoupGarou.apk" "$BUILD/aligned.apk"

echo "== [6/6] Vérification =="
"$BT/apksigner" verify "$HERE/LoupGarou.apk"
cp "$HERE/LoupGarou.apk" "$ROOT/LoupGarou.apk"
ls -lh "$HERE/LoupGarou.apk"
echo "OK -> LoupGarou.apk"
