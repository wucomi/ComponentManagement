package com.hm.component

import org.gradle.api.initialization.Settings
import java.io.File

/**
 * 依赖配置管理器
 */
class DependencyConfigManager(
    private val group: ComponentGroup,
    private val settings: Settings,
) {

    fun configureDependency(repoName: String, repoConfig: ComponentRepository) {
        repoConfig.gitConfig ?: throw IllegalArgumentException("Git config is required for $repoName")

        // 确定仓库路径
        val basePath = group.path ?: "./components"
        val repoDir = File(basePath, repoName)

        // 检查仓库目录是否存在
        if (!repoDir.exists()) {
            throw RuntimeException("Repository directory not found: ${repoDir.absolutePath}")
        }

        // 配置依赖替换
        settings.includeBuild(repoDir) { build ->
            build.dependencySubstitution { substitution ->
                val parser = GradleModuleParser()
                parser.loadModules(repoDir).forEach {
                    // 默认规则: module.子构建项目名:子构建组件名:1.0.0
                    val substitutionRule = "${group.module}.$repoName:$it:1.0.0"
                    substitution.substitute(substitution.module(substitutionRule))
                        .using(substitution.project(":$it"))
                }
                repoConfig.dependencySubstitutionAction?.let { it(substitution) }
            }
        }

        LogManager.info("Added includeBuild for: {}", repoDir.absolutePath)
    }
}
