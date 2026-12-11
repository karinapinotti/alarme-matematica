#!/bin/bash
# Build manual do Despertador Matemática (sem Gradle).
# Por que sem Gradle: neste ambiente o Gradle Daemon não funciona (o sandbox
# bloqueia conexões TCP locais, e o Daemon fala por TCP com o cliente).
# Este script usa só ferramentas locais: aapt2, kotlinc, d8, zipalign, apksigner.
set -e
cd "$(dirname "$0")"

SDK="$HOME/Android/sdk"
BT="$SDK/build-tools/34.0.0"
PLATFORM="$SDK/platforms/android-34/android.jar"
JAVA_HOME="$HOME/tools/jdk17"
KOTLINC="$HOME/tools/kotlinc/bin/kotlinc"
export JAVA_HOME PATH="$JAVA_HOME/bin:$PATH"

APK_OUT="despertador-matematica.apk"
rm -rf build "$APK_OUT"
mkdir -p build/gen build/classes build/dex

echo "== 1/6 compilando recursos (aapt2 compile)"
"$BT/aapt2" compile --dir app/src/main/res -o build/compiled.zip

echo "== 2/6 ligando recursos e gerando R.java (aapt2 link)"
"$BT/aapt2" link -o build/app-unsigned.apk \
  --manifest app/src/main/AndroidManifest.xml \
  -I "$PLATFORM" \
  build/compiled.zip \
  --auto-add-overlay \
  --version-code 1 --version-name 1.0 \
  --java build/gen

echo "== 3/6 compilando Kotlin (kotlinc)"
find app/src/main/java build/gen -name "*.kt" -o -name "*.java" > build/sources.txt
"$KOTLINC" -cp "$PLATFORM" -d build/classes @build/sources.txt

echo "== 4/6 gerando dex (d8)"
(cd build/classes && jar cf ../classes.jar .)
"$BT/d8" --lib "$PLATFORM" --release --output build/dex \
  build/classes.jar "$HOME/tools/kotlinc/lib/kotlin-stdlib.jar"

echo "== 5/6 colocando classes.dex no APK"
python3 - "$PWD/build/app-unsigned.apk" "$PWD/build/dex/classes.dex" <<'PYEOF'
import sys, zipfile
apk, dex = sys.argv[1], sys.argv[2]
with zipfile.ZipFile(apk, 'a', zipfile.ZIP_DEFLATED) as z:
    z.write(dex, 'classes.dex')
PYEOF

echo "== 6/6 alinhando e assinando (zipalign + apksigner)"
"$BT/zipalign" -f -p 4 build/app-unsigned.apk build/app-aligned.apk
if [ ! -f build/debug.keystore ]; then
  keytool -genkeypair -keystore build/debug.keystore -alias androiddebugkey \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass android -keypass android \
    -dname "CN=Android Debug,O=Android,C=US" 2>/dev/null
fi
"$BT/apksigner" sign --ks build/debug.keystore --ks-pass pass:android \
  --key-pass pass:android --out "$APK_OUT" build/app-aligned.apk

echo "== verificando"
"$BT/apksigner" verify --verbose "$APK_OUT"
ls -la "$APK_OUT"
echo "OK: $APK_OUT"
