package com.hm.component

import org.gradle.api.Plugin
import org.gradle.api.initialization.Settings

class ComponentManagementPlugin : Plugin<Settings> {
    override fun apply(settings: Settings) {
        // 创建扩展配置
        val extension = settings.extensions.create(
            "componentManagement",
            ComponentRepositoriesExtension::class.java,
            settings
        )

        // 在项目评估后执行操作
        settings.gradle.settingsEvaluated {
            // 遍历所有模块配置
            extension.groups.forEach { group ->
                LogManager.info("Processing group: path={}, module={}", group.path, group.module)

                // 拉取所有Git仓库
                val gitManager = GitRepositoryManager(group, settings)
                group.repositories.forEach { (repoName, repoConfig) ->
                    gitManager.cloneOrUpdateRepository(repoName, repoConfig)
                }

                // 生成依赖配置
                val dependencyManager = DependencyConfigManager(group, settings)
                group.repositories.forEach { (repoName, repoConfig) ->
                    dependencyManager.configureDependency(repoName, repoConfig)
                }
            }
        }
    }
}
