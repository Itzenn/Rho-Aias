package com.rhoaias.studio.domain.build

import android.content.Context
import com.rhoaias.studio.domain.model.AppConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter

/**
 * Constructor de APKs - Orquesta la compilación Gradle del template procesado.
 * Requiere que Gradle esté disponible en el sistema o embebido.
 */
class ApkBuilder(private val context: Context) {

    private val gradleWrapperDir = File(context.filesDir, "gradle")
    private val gradleHome = File(gradleWrapperDir, "gradle-8.5")

    /**
     * Compila el APK desde el proyecto procesado.
     */
    suspend fun buildApk(
        projectDir: File,
        config: AppConfig,
        onProgress: (String, Int) -> Unit = { _, _ -> }
    ): BuildResult = withContext(Dispatchers.IO) {
        try {
            onProgress("Preparando entorno de compilación...", 5)
            
            // 1. Verificar/instalar Gradle
            ensureGradleInstalled()
            
            // 2. Configurar signing si está habilitado
            if (config.signingConfig.enabled && config.signingConfig.storeFile.isNotBlank()) {
                configureSigning(projectDir, config)
            }
            
            // 3. Configurar ABI filters
            configureAbiFilters(projectDir, config)
            
            // 4. Ejecutar Gradle assembleRelease
            onProgress("Compilando APK (esto puede tomar varios minutos)...", 20)
            val result = runGradleBuild(projectDir, onProgress)
            
            if (!result.success) {
                return@withContext BuildResult(success = false, error = result.error)
            }
            
            // 5. Localizar APK generado
            onProgress("Localizando APK generado...", 95)
            val apkFile = findApkFile(projectDir)
            
            if (apkFile == null) {
                return@withContext BuildResult(success = false, error = "No se encontró APK generado")
            }
            
            // 6. Copiar a directorio de salida público
            val outputDir = File(context.getExternalFilesDir(null), "generated_apks")
            outputDir.mkdirs()
            val finalApk = File(outputDir, "${config.packageName}_v${config.versionName}.apk")
            apkFile.copyTo(finalApk)
            
            onProgress("¡Compilación completada!", 100)
            
            BuildResult(
                success = true,
                apkPath = finalApk.absolutePath,
                apkSize = finalApk.length()
            )
        } catch (e: Exception) {
            BuildResult(success = false, error = e.message ?: "Error en compilación: ${e::class.java.simpleName}")
        }
    }

    private fun ensureGradleInstalled() {
        if (!gradleHome.exists()) {
            gradleWrapperDir.mkdirs()
            // En producción, descargar Gradle distribution
            // Por ahora asumimos que gradle está en PATH
        }
    }

    private fun configureSigning(projectDir: File, config: AppConfig) {
        val gradleProperties = File(projectDir, "gradle.properties")
        val signingProps = """
            signing.storeFile=${config.signingConfig.storeFile}
            signing.storePassword=${config.signingConfig.storePassword}
            signing.keyAlias=${config.signingConfig.keyAlias}
            signing.keyPassword=${config.signingConfig.keyPassword}
        """.trimIndent()
        
        val existing = if (gradleProperties.exists()) gradleProperties.readText() else ""
        if (!existing.contains("signing.storeFile")) {
            FileOutputStream(gradleProperties, true).use { fos ->
                OutputStreamWriter(fos).use { writer ->
                    writer.write("\n# RhoAias Signing Config\n$signingProps\n")
                }
            }
        }
    }

    private fun configureAbiFilters(projectDir: File, config: AppConfig) {
        val buildGradle = File(projectDir, "app/build.gradle.kts")
        if (!buildGradle.exists()) return
        
        var content = buildGradle.readText()
        val abiFilters = config.uiConfig.abiFilters?.joinToString(", ") { "\"$it\"" } ?: "\"arm64-v8a\", \"armeabi-v7a\""
        
        // Reemplazar o agregar abiFilters
        if (content.contains("abiFilters")) {
            content = content.replace(
                "\\s*abiFilters\\s*\\([^)]*\\)".toRegex(),
                "        abiFilters($abiFilters)"
            )
        } else {
            // Insertar en defaultConfig
            content = content.replace(
                "defaultConfig \\{".toRegex(),
                "defaultConfig {\n        abiFilters($abiFilters)"
            )
        }
        
        buildGradle.writeText(content)
    }

    private fun runGradleBuild(projectDir: File, onProgress: (String, Int) -> Unit): GradleResult {
        val gradleCmd = if (File(projectDir, "gradlew").exists()) {
            "./gradlew"
        } else {
            "gradle"
        }
        
        val commands = listOf(
            "$gradleCmd clean",
            "$gradleCmd assembleRelease"
        )
        
        var lastOutput = ""
        for ((index, cmd) in commands.withIndex()) {
            val progress = 20 + (index * 75 / commands.size)
            onProgress("Ejecutando: $cmd", progress)
            
            val pb = ProcessBuilder(*cmd.split(" "))
                .directory(projectDir)
                .redirectErrorStream(true)
            
            val process = pb.start()
            val output = process.inputStream.readText()
            lastOutput = output
            val exitCode = process.waitFor()
            
            if (exitCode != 0) {
                return GradleResult(success = false, error = "Gradle falló (código $exitCode):\n$output")
            }
        }
        
        return GradleResult(success = true)
    }

    private fun findApkFile(projectDir: File): File? {
        val outputsDir = File(projectDir, "app/build/outputs/apk/release")
        if (!outputsDir.exists()) return null
        
        return outputsDir.walkTopDown()
            .filter { it.extension == "apk" && it.name.contains("release") && !it.name.contains("unsigned") }
            .maxByOrNull { it.length() }
    }

    data class BuildResult(
        val success: Boolean,
        val apkPath: String? = null,
        val apkSize: Long? = null,
        val error: String? = null
    )

    private data class GradleResult(
        val success: Boolean,
        val error: String? = null
    )
}