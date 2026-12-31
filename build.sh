#!/bin/sh
# Needs: JDK, aapt, dx (dalvik-exchange), zipalign, apksigner, Android platform android.jar
set -e
J=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
rm -rf build; mkdir -p build/classes
[ -f mart.keystore ] || keytool -genkeypair -keystore mart.keystore -storepass martbilling -keypass martbilling -alias mart -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Mart Billing"
javac -source 8 -target 8 -bootclasspath $J -d build/classes src/com/martbilling/app/*.java
dalvik-exchange --dex --output=build/classes.dex build/classes
aapt package -f -M AndroidManifest.xml -S res -A assets -I $J -F build/raw.apk
(cd build && zip -q raw.apk classes.dex)
zipalign -f 4 build/raw.apk build/aligned.apk
apksigner sign --ks mart.keystore --ks-pass pass:martbilling --out MartBilling.apk build/aligned.apk
