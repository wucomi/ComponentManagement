package com.hm.component

import org.gradle.api.GradleException
import java.io.File

class GradleModuleParser {

    fun loadModules(repoDir: File): List<String> {
        try {
            val settingsFile = File(repoDir, "settings.gradle")
            val settingsKtsFile = File(repoDir, "settings.gradle.kts")

            val settingsContent = if (settingsFile.exists()) {
                settingsFile.readText()
            } else if (settingsKtsFile.exists()) {
                settingsKtsFile.readText()
            } else {
                LogManager.warn("No settings file found in build directory: {}", repoDir.absolutePath)
                return emptyList()
            }

            val cleanedContent = settingsContent
                .replace(Regex("//.*"), "") // 移除单行注释
                .replace(Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL), "") // 移除多行注释

            val modules = mutableListOf<String>()
            cleanedContent.lines().forEach { line ->
                LogManager.debug("Processing line: {}", line)
                val includePattern = Regex(" *include +(':.+')( *, *':.+')*")
                val matchResult = includePattern.matches(line)
                LogManager.debug("Match result: {}", matchResult)
                if (matchResult) {
                    val matchModules = line.removeRange(0 until line.indexOfFirst { it == ':' })
                        .split(",")
                        .map { it.trim().removePrefix(":").removeSuffix("'") }
                    modules.addAll(matchModules)
                }
            }

            LogManager.info("Loaded {} modules from {}: {}", modules.size, repoDir.name, modules)
            return modules
        } catch (e: Exception) {
            throw GradleException("加载子构建模块失败: ${repoDir.absolutePath}", e)
        }
    }
}