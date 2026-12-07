package com.rhoaias.studio.ui.viewmodel

import android.app.Application
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rhoaias.studio.domain.build.ApkBuilder
import com.rhoaias.studio.domain.build.TemplateProcessor
import com.rhoaias.studio.domain.model.AppConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class StudioViewModel(application: Application) : ViewModel() {

    private val _config = MutableLiveData<AppConfig>(AppConfig())
    val config: LiveData<AppConfig> = _config

    private val _isBuilding = MutableLiveData<Boolean>(false)
    val isBuilding: LiveData<Boolean> = _isBuilding

    private val _buildProgress = MutableLiveData<Int>(0)
    val buildProgress: LiveData<Int> = _buildProgress

    private val _buildStatus = MutableLiveData<String>("")
    val buildStatus: LiveData<String> = _buildStatus

    private val templateProcessor = TemplateProcessor()
    private val apkBuilder = ApkBuilder(application)

    fun updateConfig(newConfig: AppConfig) {
        _config.value = newConfig.copy(updatedAt = System.currentTimeMillis())
    }

    fun buildApk() {
        val currentConfig = _config.value ?: return
        _isBuilding.value = true
        _buildProgress.value = 0
        _buildStatus.value = "Iniciando..."

        viewModelScope.launch(Dispatchers.IO) {
            try {
                // 1. Procesar template
                _buildStatus.postValue("Procesando template...")
                _buildProgress.postValue(5)
                
                val templateDir = File(application.filesDir, "webview-template")
                val outputDir = File(application.filesDir, "build_output/${currentConfig.packageName}")
                
                // Copiar template embebido si no existe
                if (!templateDir.exists()) {
                    copyTemplateFromAssets(templateDir)
                }
                
                val processResult = templateProcessor.processTemplate(
                    config = currentConfig,
                    templateDir = templateDir,
                    outputDir = outputDir,
                    assetsZip = null // TODO: obtener ZIP seleccionado
                ).await()

                if (!processResult.success) {
                    throw Exception(processResult.error ?: "Error procesando template")
                }

                // 2. Compilar APK
                _buildStatus.postValue("Compilando APK...")
                _buildProgress.postValue(20)

                val buildResult = apkBuilder.buildApk(
                    projectDir = processResult.outputDir!!,
                    config = currentConfig,
                    onProgress = { status, progress ->
                        _buildStatus.postValue(status)
                        _buildProgress.postValue(progress)
                    }
                ).await()

                if (buildResult.success) {
                    _buildStatus.postValue("¡APK generado en: ${buildResult.apkPath}")
                    _buildProgress.postValue(100)
                } else {
                    throw Exception(buildResult.error ?: "Error en compilación")
                }
            } catch (e: Exception) {
                _buildStatus.postValue("Error: ${e.message}")
                _buildProgress.postValue(0)
            } finally {
                _isBuilding.postValue(false)
            }
        }
    }

    fun importAssets() {
        // TODO: Implementar selector de archivos ZIP
    }

    private fun copyTemplateFromAssets(destDir: File) {
        // Copiar template embebido en assets al almacenamiento interno
        // Esto se hace una sola vez al primer uso
    }
}