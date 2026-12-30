# Building Parakeetype SV+EN

Use Linux with JDK 21, the Android SDK platform `android-37.1`, Android Build Tools 37.0.0, Bash, curl, Python 3.11+ and OpenSSL. Set JAVA_HOME and ANDROID_HOME. Run the following commands in Bash from the repository root. Allow space for the Gradle cache, model archives and several copies of a roughly 1.36 GB APK.

## Local build

Generate a signing key once. Keep both files outside the checkout in a private backup. Anyone with both files can sign updates to your installation.

```bash
umask 077
keydir="$HOME/.local/share/parakeetype-sven"
mkdir -p "$keydir"
export KEYSTORE="$keydir/update-key.p12"
export PASSWORD_FILE="$keydir/password.txt"
if [[ ! -e "$KEYSTORE" && ! -e "$PASSWORD_FILE" ]]; then
    openssl rand -hex 32 > "$PASSWORD_FILE" &&
    keytool -genkeypair -keystore "$KEYSTORE" -storetype PKCS12 \
      -alias sven -keyalg RSA -keysize 3072 -dname "CN=Local SV EN" \
      -storepass:file "$PASSWORD_FILE" -validity 12000
fi
```

With those variables set, compile and package the app.

```bash
./gradlew --max-workers=2 -Pkotlin.compiler.execution.strategy=in-process assembleRelease &&
./package.sh &&
python3 verification/check_apk.py
```

Install **Parakeetype-SV-EN.apk** from the project root. The intermediate Gradle output lacks the signing step and the bundled models. The app needs about 1.3 GB of additional space on first launch for the verified local copies. To update an existing installation, use the same signing key and increment the base version code in app/build.gradle.kts. A different key cannot update someone else's build in place.

## Model downloads

[bundle.py](bundle.py) obtains the pinned files linked in the [README](README.md#model-sources-and-attribution). Run `python3 bundle.py pack --fetch-only` to prepare them ahead of time. The weights and the generated APK remain local. If you have already downloaded the files, run `./package.sh /path/to/pack` with the relative paths listed in [model-checksums.txt](model-checksums.txt). Every file must pass SHA-256 verification. Check the source and replace a damaged download if verification fails.

The packaging script adds uncompressed assets and license notices, aligns the APK, signs it with the local key and verifies its signature. The model installer checks the files again during extraction.

## Testing

The optional Linux x86-64 smoke test uses espeak-ng, FFmpeg and libseccomp.so.2. It creates local synthetic clips, then runs the compiled Kotlin inference code with desktop ONNX Runtime and small Android logging and memory stubs. The runner disables ONNX telemetry and blocks IP sockets in its test JVM. The setup commands may download dependencies.

```bash
python3 bundle.py pack --fetch-only
./verification/make-fixtures.sh
./gradlew --max-workers=1 -Pkotlin.compiler.execution.strategy=in-process :app:compileDebugUnitTestKotlin
./verification/run-junit.sh
```

The tests check language selection, nonempty previews and an expected city in each final result. They do not exercise Android microphone permissions, platform language classification, keyboard switching or lifecycle events. To check a physical installation, try a short phrase in each manual mode, then a longer sentence in Auto with airplane mode on. Check the first preview, the final text and the return to your regular keyboard.
