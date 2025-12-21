package com.hm.component

import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session
import org.eclipse.jgit.api.CloneCommand
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.PullCommand
import org.eclipse.jgit.transport.SshSessionFactory
import org.eclipse.jgit.transport.SshTransport
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider
import org.eclipse.jgit.transport.ssh.jsch.JschConfigSessionFactory
import org.eclipse.jgit.transport.ssh.jsch.OpenSshConfig
import org.eclipse.jgit.util.FS
import org.gradle.api.initialization.Settings
import java.io.File

/**
 * Git仓库管理器
 */
class GitRepositoryManager(private val group: ComponentGroup, private val settings: Settings) {
    init {
        JSch.setLogger(object : com.jcraft.jsch.Logger {
            override fun isEnabled(level: Int): Boolean {
                return true
            }

            override fun log(level: Int, message: String) {
                LogManager.debug("JSch log: $message")
            }
        })
    }

    private fun configureSshTransport(credentials: GitCredentials?) {
        val sshSessionFactory = object : JschConfigSessionFactory() {
            override fun configure(hc: OpenSshConfig.Host?, session: Session?) {
                super.configure(hc, session)
                // 设置 SSH 客户端在连接远程服务器时不进行严格的主机密钥检查
                session?.setConfig("StrictHostKeyChecking", "no")
            }

            override fun createDefaultJSch(fs: FS?): JSch {
                val jsch = super.createDefaultJSch(fs)
                // 如果有私钥路径，添加身份
                LogManager.debug(
                    "Configuring SSH transport: privateKeyPath={}, passphrase={}",
                    credentials?.privateKeyPath,
                    if (credentials?.passphrase != null) "****" else null
                )
                val passphrase = credentials?.passphrase
                listOf("/.ssh/id_rsa","/.ssh/id_ecdsa", "/.ssh/id_ed25519").forEach {
                    val path = "${System.getProperty("user.home")}$it"
                    if (File(path).exists()) {
                        jsch.addIdentity(path, passphrase)
                    }
                }
                credentials?.privateKeyPath?.let {
                    jsch.addIdentity(it, passphrase)
                }
                return jsch
            }
        }
        SshSessionFactory.setInstance(sshSessionFactory)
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
        LogManager.info("settings.rootDir: {}", settings.rootDir)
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
        val credentials = gitConfig.credentials

        if (credentials?.username != null && credentials.password != null) {
            cloneCommand.setCredentialsProvider(
                UsernamePasswordCredentialsProvider(credentials.username, credentials.password)
            )
            LogManager.debug("Credentials configured for HTTPS authentication: {}", url)
        } else {
            LogManager.debug("No credentials configured for: {}", url)
        }

        if (isSshUrl(url)) {
            // SSH URL且有SSH凭证，配置SSH传输
            configureSshTransport(credentials)
            cloneCommand.setTransportConfigCallback { transport ->
                if (transport is SshTransport) {
                    // SSH配置已通过SshSessionFactory设置
                    LogManager.debug("SSH transport configured for: {}", url)
                }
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
            val credentials = gitConfig.credentials
            if (credentials?.username != null && credentials.password != null) {
                pullCommand.setCredentialsProvider(
                    UsernamePasswordCredentialsProvider(credentials.username, credentials.password)
                )
            }
            val remoteUrl = git.repository.config.getString("remote", "origin", "url")
            if (remoteUrl != null && isSshUrl(remoteUrl)) {
                // SSH URL，配置SSH传输
                configureSshTransport(credentials)
                pullCommand.setTransportConfigCallback { transport ->
                    if (transport is SshTransport) {
                        // SSH配置已通过SshSessionFactory设置
                        LogManager.debug("SSH transport configured for: {}", remoteUrl)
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
