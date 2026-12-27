set -e
cd "$(dirname "$0")/../${1:-video}"; N=${1:-video}; B=$(ls -d $ANDROID_HOME/build-tools/* | sort -V | tail -1); A=$(ls -d $ANDROID_HOME/platforms/android-3[4-6] | sort -V | head -1)/android.jar
mkdir -p o/c; javac -source 8 -target 8 -nowarn -cp $A -d o/c $(find src -name "*.java"); $B/d8 --min-api 28 --lib $A --output o $(find o/c -name '*.class')
$B/aapt2 link -o o/v.apk --manifest AndroidManifest.xml -I $A; (cd o && zip -q v.apk classes.dex); $B/zipalign -f 4 o/v.apk o/va.apk
keytool -genkeypair -keystore o/k.jks -storepass sinov123 -keypass sinov123 -alias s -keyalg RSA -dname CN=s >/dev/null 2>&1
$B/apksigner sign --ks o/k.jks --ks-pass pass:sinov123 --out ../../$N.apk o/va.apk; ls -l ../../$N.apk
