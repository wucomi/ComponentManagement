package com.hm.component

import com.jcraft.jsch.JSch
import org.eclipse.jgit.api.CloneCommand
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.PullCommand
import org.eclipse.jgit.transport.SshSessionFactory
import org.eclipse.jgit.transport.SshTransport
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider
import org.eclipse.jgit.transport.ssh.jsch.JschConfigSessionFactory
import org.eclipse.jgit.util.FS
import org.gradle.api.initialization.Settings
import java.io.File

/**
 * Git仓库管理器
 */
class GitRepositoryManager(private val group: ComponentGroup, private val settings: Settings) {

    private fun configureSshTransport(credentials: GitCredentials): Boolean {
        if (credentials.privateKeyPath != null) {
            val sshSessionFactory = object : JschConfigSessionFactory() {
                override fun createDefaultJSch(fs: FS?): JSch {
                    val jsch = super.createDefaultJSch(fs)
                    // 如果有私钥路径，添加身份
                    LogManager.debug(
                        "Configuring SSH transport: privateKeyPath={}, passphrase={}",
                        credentials.privateKeyPath,
                        if (credentials.passphrase != null) "****" else null
                    )
                    credentials.privateKeyPath?.let { keyPath ->
                        val passphrase = credentials.passphrase
                        jsch.addIdentity(keyPath, passphrase)
                    }
                    return jsch
                }
            }
            SshSessionFactory.setInstance(sshSessionFactory)
            return true
        }
        return false
    }

    private fun isSshUrl(url: String): Boolean {
        return url.startsWith("git@") || url.startsWith("ssh://")
    }

    fun cloneOrUpdateRepository(repoName: String, repoConfig: ComponentRepository) {
        val gitConfig = repoConfig.gitConfig ?: throw IllegalArgumentException("Git config is required for $repoName")
        val url = gitConfig.url ?: throw IllegalArgumentException("Git URL is required for $repoName")

        // 本地仓库路径
        val targetPath = File(group.path ?: "./components")
        val basePath = if (targetPath.isAbsolute) {
            targetPath.absolutePath
        } else {
            File(settings.rootDir, targetPath.path).absolutePath
        }
        val repoDir = File(basePath, repoName)

        try {
            if (repoDir.exists()) {
                // 仓库已存在，执行更新
                updateRepository(repoDir, gitConfig)
            } else {
                // 仓库不存在，执行克隆
                cloneRepository(url, repoDir, gitConfig)
            }
        } catch (e: Exception) {
            throw RuntimeException("Failed to handle repository $repoName: ${e.message}", e)
        }
    }

    private fun cloneRepository(url: String, repoDir: File, gitConfig: GitConfig) {
        LogManager.info("Cloning repository: {} -> {}", url, repoDir)

        val cloneCommand: CloneCommand = Git.cloneRepository()
            .setURI(url)
            .setDirectory(repoDir)

        // 设置凭证
        gitConfig.credentials?.let { creds ->
            if (creds.username != null && creds.password != null) {
                cloneCommand.setCredentialsProvider(
                    UsernamePasswordCredentialsProvider(creds.username, creds.password)
                )
                LogManager.debug("Credentials configured for HTTPS authentication: {}", url)
            } else if (isSshUrl(url)) {
                // SSH URL且有SSH凭证，配置SSH传输
                configureSshTransport(creds)
                cloneCommand.setTransportConfigCallback { transport ->
                    if (transport is SshTransport) {
                        // SSH配置已通过SshSessionFactory设置
                        LogManager.debug("SSH transport configured for: {}", url)
                    }
                }
            } else {
                LogManager.debug("No credentials configured for: {}", url)
            }
        }

        // 设置检出选项
        when {
            gitConfig.branch != null -> cloneCommand.setBranch("refs/heads/${gitConfig.branch}")
            gitConfig.tag != null -> cloneCommand.setBranch("refs/tags/${gitConfig.tag}")
        }

        cloneCommand.call()

        // 如果指定了特定提交，检出到该提交
        if (gitConfig.commit != null) {
            Git.open(repoDir).use {
                it.checkout()
                    .setName(gitConfig.commit)
                    .call()
            }
        }

        LogManager.info("Repository cloned successfully: {}", repoDir)
    }

    private fun updateRepository(repoDir: File, gitConfig: GitConfig) {
        LogManager.info("Updating repository: {}", repoDir)

        Git.open(repoDir).use { git ->
            val pullCommand: PullCommand = git.pull()

            // 设置凭证
            gitConfig.credentials?.let { creds ->
                if (creds.username != null && creds.password != null) {
                    pullCommand.setCredentialsProvider(
                        UsernamePasswordCredentialsProvider(creds.username, creds.password)
                    )
                } else {
                    // 检查是否为SSH URL（通过仓库的remote URL判断）
                    val remoteUrl = git.repository.config.getString("remote", "origin", "url")
                    if (remoteUrl != null && isSshUrl(remoteUrl)) {
                        // SSH URL，配置SSH传输
                        configureSshTransport(creds)
                        pullCommand.setTransportConfigCallback { transport ->
                            if (transport is SshTransport) {
                                // SSH配置已通过SshSessionFactory设置
                                LogManager.debug("SSH transport configured for: {}", remoteUrl)
                            }
                        }
                    } else {
                        LogManager.debug("No SSH configuration needed for: {}", remoteUrl)
                    }
                }
            }

            // 执行拉取
            pullCommand.call()

            // 如果指定了特定提交、标签或分支，检出到相应位置
            when {
                gitConfig.commit != null -> {
                    git.checkout()
                        .setName(gitConfig.commit)
                        .call()
                }

                gitConfig.tag != null -> {
                    git.checkout()
                        .setName("refs/tags/${gitConfig.tag}")
                        .call()
                }

                gitConfig.branch != null -> {
                    git.checkout()
                        .setName("refs/heads/${gitConfig.branch}")
                        .call()
                }

                else -> {}
            }
        }

        LogManager.info("Repository updated successfully: {}", repoDir)
    }
}
