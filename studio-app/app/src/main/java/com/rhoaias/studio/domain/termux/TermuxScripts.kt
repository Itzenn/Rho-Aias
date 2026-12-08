package com.rhoaias.studio.domain.termux

import android.util.Base64
import com.rhoaias.studio.domain.model.AppConfig

/** Scripts de bash que el Estudio ejecuta dentro de Termux. */
object TermuxScripts {

    const val DEFAULT_REPO = "https://github.com/Itzenn/Rho-Aias.git"
    private const val ENV = "\$HOME/.rho-aias/env.sh"
    private const val CMDLINE_TOOLS =
        "https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip"

    /** Envuelve un script para que su salida llegue en vivo al Estudio. */
    fun wrap(script: String, port: Int): String = """
exec >/dev/tcp/127.0.0.1/$port 2>&1 || exit 97
export TERM=dumb
[ -f "$ENV" ] && . "$ENV"
(
$script
)
echo "${LogServer.EXIT_MARK} ${'$'}?"
""".trimIndent()

    val check = """
echo "Termux conectado ✔"
echo "Arquitectura: ${'$'}(uname -m)  Android: ${'$'}(getprop ro.build.version.release)"
for c in java git aapt2 unzip wget; do
  if command -v ${'$'}c >/dev/null 2>&1; then echo "  ✔ ${'$'}c"; else echo "  ✘ ${'$'}c (falta)"; fi
done
[ -d "${'$'}HOME/android-sdk/platforms/android-34" ] && echo "  ✔ Android SDK 34" || echo "  ✘ Android SDK 34 (falta)"
[ -d "${'$'}HOME/rho-aias/.git" ] && echo "  ✔ Proyecto Rho-Aias" || echo "  ✘ Proyecto Rho-Aias (falta)"
[ -d "${'$'}HOME/storage/downloads" ] && echo "  ✔ Acceso a Descargas" || echo "  · Sin acceso a Descargas (opcional: termux-setup-storage)"
df -h "${'$'}HOME" | tail -1 | awk '{print "Espacio libre: "${'$'}4}'
""".trimIndent()

    val installPackages = """
set -e
export DEBIAN_FRONTEND=noninteractive
echo "== Actualizando repositorios =="
yes 2>/dev/null | pkg update -y -o Dpkg::Options::=--force-confnew
echo "== Instalando Java 17, git, aapt2 y utilidades =="
yes 2>/dev/null | pkg install -y -o Dpkg::Options::=--force-confnew openjdk-17 git aapt2 wget unzip which
java -version
echo "Paquetes listos ✔"
""".trimIndent()

    val installSdk = """
set -e
SDK="${'$'}HOME/android-sdk"
LOCK="${'$'}HOME/.rho-aias/sdk.lock"
mkdir -p "${'$'}SDK/cmdline-tools" "${'$'}HOME/.rho-aias"
if ! mkdir "${'$'}LOCK" 2>/dev/null; then
  echo "Ya hay una instalación del SDK en curso. Si no es así, borra ${'$'}LOCK"
  exit 3
fi
trap 'rmdir "${'$'}LOCK" 2>/dev/null' EXIT
command -v wget >/dev/null || { echo "Falta wget: ejecuta antes el paso 5a (Paquetes)"; exit 4; }
SM="${'$'}SDK/cmdline-tools/latest/bin/sdkmanager"
if [ ! -f "${'$'}SM" ]; then
  echo "== Descargando Android command-line tools (~150 MB) =="
  Z="${'$'}{TMPDIR:-${'$'}PREFIX/tmp}/cmdline-tools.zip"
  for intento in 1 2 3; do
    rm -f "${'$'}Z.part"
    wget -q --show-progress --progress=dot:giga -O "${'$'}Z.part" "$CMDLINE_TOOLS" && unzip -tq "${'$'}Z.part" >/dev/null && break
    echo "Descarga dañada o incompleta, reintento ${'$'}intento/3..."
    [ ${'$'}intento = 3 ] && { echo "No se pudo descargar bien el SDK. Revisa tu conexión."; exit 5; }
  done
  mv "${'$'}Z.part" "${'$'}Z"
  rm -rf "${'$'}SDK/cmdline-tools/latest" "${'$'}SDK/cmdline-tools/cmdline-tools"
  unzip -q "${'$'}Z" -d "${'$'}SDK/cmdline-tools"
  mv "${'$'}SDK/cmdline-tools/cmdline-tools" "${'$'}SDK/cmdline-tools/latest"
  rm -f "${'$'}Z"
fi
export JAVA_HOME="${'$'}PREFIX/lib/jvm/java-17-openjdk"
export PATH="${'$'}JAVA_HOME/bin:${'$'}PATH"
# sdkmanager usa #!/usr/bin/env, que no existe en Termux: se ejecuta con sh directamente
echo "== Aceptando licencias =="
yes 2>/dev/null | sh "${'$'}SM" --sdk_root="${'$'}SDK" --licenses >/dev/null || true
echo "== Instalando plataforma 34 y build-tools 34.0.0 (~200 MB) =="
for intento in 1 2 3 4; do
  sh "${'$'}SM" --sdk_root="${'$'}SDK" "platforms;android-34" "build-tools;34.0.0" || true
  if [ -f "${'$'}SDK/platforms/android-34/android.jar" ] && [ -d "${'$'}SDK/build-tools/34.0.0" ]; then break; fi
  [ ${'$'}intento = 4 ] && { echo "✘ No se pudo instalar el SDK (conexión cortada). Vuelve a intentarlo con wifi estable."; exit 6; }
  echo "La descarga se cortó, reintento ${'$'}intento/3 en 5 s..."
  sleep 5
done
cat > "$ENV" <<ENVEOF
export ANDROID_HOME="${'$'}SDK"
export ANDROID_SDK_ROOT="${'$'}SDK"
export JAVA_HOME="${'$'}PREFIX/lib/jvm/java-17-openjdk"
export PATH="\${'$'}JAVA_HOME/bin:\${'$'}PATH"
ENVEOF
echo "Android SDK listo ✔"
""".trimIndent()

    fun cloneProject(repo: String) = """
set -e
if [ -d "${'$'}HOME/rho-aias/.git" ]; then
  echo "== Actualizando proyecto =="
  cd "${'$'}HOME/rho-aias" && git fetch --depth 1 origin && git reset --hard FETCH_HEAD
else
  echo "== Clonando $repo =="
  git clone --depth 1 "$repo" "${'$'}HOME/rho-aias"
fi
cd "${'$'}HOME/rho-aias" && git log -1 --format='Versión: %h %s'
echo "sdk.dir=${'$'}ANDROID_HOME" > local.properties
echo "Proyecto listo ✔"
""".trimIndent()

    /** Compila un APK con la configuración del Estudio. */
    fun build(config: AppConfig, configJson: String, permissionsXml: String, release: Boolean): String {
        val b64Config = b64(configJson)
        val b64Perms = b64(permissionsXml)
        val pkg = config.packageName.filter { it.isLetterOrDigit() || it == '.' || it == '_' }
        val name = sedEscape(xmlEscape(config.name))
        val fileName = config.name.filter { it.isLetterOrDigit() || it == '-' || it == '_' }.ifBlank { "app" }
        val task = if (release) "assembleRelease" else "assembleDebug"
        val variant = if (release) "release" else "debug"
        val sig = config.signingConfig
        val signing = if (release && sig.enabled && sig.storeFile.isNotBlank()) {
            val raw = sig.storeFile.replace("'", "").replace("\"", "")
            val path = if (raw.startsWith("~")) "\$HOME" + raw.substring(1) else raw
            "export KEYSTORE_PATH=\"$path\" KEYSTORE_PASSWORD='${sig.storePassword.replace("'", "'\\''")}' " +
                "KEY_ALIAS='${sig.keyAlias.replace("'", "'\\''")}' KEY_PASSWORD='${sig.keyPassword.replace("'", "'\\''")}'\n" +
                "echo \"Firmando con keystore propio\""
        } else "echo \"Firma: clave de depuración\""
        return """
set -e
[ -d "${'$'}HOME/android-sdk/platforms/android-34" ] || { echo "Falta el Android SDK: haz antes el paso 5b"; exit 4; }
[ -d "${'$'}HOME/rho-aias/.git" ] || { echo "Falta el proyecto: haz antes el paso 6"; exit 4; }
cd "${'$'}HOME/rho-aias"
git checkout -- . 2>/dev/null || true
W=webview-template/app
echo "== Aplicando configuración: ${config.name} ($pkg) =="
mkdir -p ${'$'}W/src/main/assets
echo '$b64Config' | base64 -d > ${'$'}W/src/main/assets/config.json
echo '$b64Perms' | base64 -d > ${'$'}TMPDIR/rho_perms.xml
sed -i "/(sin permisos opcionales por defecto)/r ${'$'}TMPDIR/rho_perms.xml" ${'$'}W/src/main/AndroidManifest.xml
sed -i 's/applicationId = ".*"/applicationId = "$pkg"/' ${'$'}W/build.gradle.kts
sed -i 's/versionCode = [0-9]*/versionCode = ${config.versionCode}/' ${'$'}W/build.gradle.kts
sed -i 's/versionName = ".*"/versionName = "${sedEscape(config.versionName)}"/' ${'$'}W/build.gradle.kts
sed -i 's|<string name="app_name"\([^>]*\)>[^<]*</string>|<string name="app_name"\1>$name</string>|' ${'$'}W/src/main/res/values/strings.xml
echo "sdk.dir=${'$'}ANDROID_HOME" > local.properties
chmod +x gradlew
$signing
echo "== Compilando ($variant). La primera vez tarda bastante =="
./gradlew :webview-template:$task --no-daemon --console=plain \
  -Pandroid.aapt2FromMavenOverride=${'$'}PREFIX/bin/aapt2 \
  -Dorg.gradle.jvmargs="-Xmx2g -Dfile.encoding=UTF-8"
APK=${'$'}(ls -t ${'$'}W/build/outputs/apk/$variant/*.apk | head -1)
OUT="${'$'}HOME/rho-aias-apks"; mkdir -p "${'$'}OUT"
cp "${'$'}APK" "${'$'}OUT/$fileName-${config.versionName}-$variant.apk"
echo "APK: ${'$'}OUT/$fileName-${config.versionName}-$variant.apk"
if [ -d "${'$'}HOME/storage/downloads" ]; then
  mkdir -p "${'$'}HOME/storage/downloads/RhoAias"
  cp "${'$'}APK" "${'$'}HOME/storage/downloads/RhoAias/$fileName-${config.versionName}-$variant.apk"
  echo "Copia en Descargas/RhoAias ✔"
fi
echo "APK_LISTO=${'$'}OUT/$fileName-${config.versionName}-$variant.apk"
""".trimIndent()
    }

    /** Genera un keystore propio en ~/rho-aias-claves (si ya existe, lo conserva). */
    fun createKeystore(pkg: String, pass: String, alias: String, dname: String): String {
        val safePkg = pkg.filter { it.isLetterOrDigit() || it == '.' || it == '_' }
        val safeDn = dname.filter { it.isLetterOrDigit() || it == ' ' || it == '=' }
        return """
set -e
mkdir -p "${'$'}HOME/rho-aias-claves"
K="${'$'}HOME/rho-aias-claves/$safePkg.jks"
if [ -f "${'$'}K" ]; then
  echo "Ya existe una clave para $safePkg. Se conserva (cambiarla impediría actualizar la app)."
  echo "Si el Estudio perdió la contraseña, borra ${'$'}K y vuelve a crearla."
  exit 0
fi
keytool -genkeypair -keystore "${'$'}K" -alias '$alias' -keyalg RSA -keysize 2048 -validity 10000 \
  -storepass '$pass' -keypass '$pass' -dname '$safeDn' -noprompt
echo "Clave creada: ${'$'}K ✔"
echo "Guárdala con copia de seguridad: sin ella no podrás actualizar esta app."
""".trimIndent()
    }

    fun install(apkPath: String) = """
termux-open --view "${apkPath.replace("\"", "")}" && echo "Abriendo instalador..."
""".trimIndent()

    private fun b64(s: String) = Base64.encodeToString(s.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
    private fun xmlEscape(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("'", "’").replace("\"", "”")
    private fun sedEscape(s: String) = s.replace("\\", "\\\\").replace("|", "\\|").replace("/", "\\/").replace("&", "\\&").replace("'", "")
}
