package com.hm.component

import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.testfixtures.ProjectBuilder
import java.io.File

class GradleModuleParser {

    /**
     * 获取子构建所有有效模块
     * @param repoDir 子构建根目录
     */
    fun loadModules(repoDir: File): List<String> {
        try {
            val settingsFile = File(repoDir, "settings.gradle")
            val settingsKtsFile = File(repoDir, "settings.gradle.kts")
            if (!settingsFile.exists() && !settingsKtsFile.exists()) {
                LogManager.warn("No settings file found in build directory: {}", repoDir.absolutePath)
                return emptyList()
            }

            val rootProject: Project = ProjectBuilder.builder()
                .withProjectDir(repoDir)
                .build()

            val modules = mutableListOf<String>()
            rootProject.subprojects.forEach { subProject ->
                val module = subProject.name
                modules.add(module)
                LogManager.debug("Found module: {}", module)
            }

            LogManager.info("Loaded {} modules from {}: {}", modules.size, repoDir.name, modules)
            return modules
        } catch (e: Exception) {
            throw GradleException("加载子构建模块失败: ${repoDir.absolutePath}", e)
        }
    }
}