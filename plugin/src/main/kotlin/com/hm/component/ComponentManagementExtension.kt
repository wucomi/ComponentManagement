package com.hm.component

import groovy.lang.MissingMethodException
import org.gradle.api.artifacts.DependencySubstitutions
import org.gradle.api.initialization.Settings

open class ComponentRepositoriesExtension(private val settings: Settings) {
    val groups = mutableListOf<ComponentGroup>()

    @JvmName("groupKotlin")
    fun group(action: ComponentGroup.() -> Unit) {
        groups.add(ComponentGroup(settings).apply(action))
    }

    fun group(action: groovy.lang.Closure<*>) {
        val group = ComponentGroup(settings)
        action.delegate = group
        action.resolveStrategy = groovy.lang.Closure.DELEGATE_FIRST
        action.call()
        groups.add(group)
    }
}

class ComponentGroup(private val settings: Settings) {
    val repositories = mutableMapOf<String, ComponentRepository>()
    var path: String? = null
    var module: String? = null

    operator fun String.invoke(action: ComponentRepository.() -> Unit) {
        repositories[this] = ComponentRepository(settings).apply(action)
    }

    fun methodMissing(name: String, arg: Any): Any? {
        if (arg is groovy.lang.Closure<*>) {
            repositories[name] = ComponentRepository(settings).apply {
                arg.delegate = this
                arg.resolveStrategy = groovy.lang.Closure.DELEGATE_FIRST
                arg.call()
            }
            return this
        }
        throw MissingMethodException(name, this.javaClass, arrayOf(arg))
    }

    fun methodMissing(name: String, vararg args: Any?): Any? {
        if (args.size == 1 && args[0] is groovy.lang.Closure<*>) {
            val closure = args[0] as groovy.lang.Closure<*>
            repositories[name] = ComponentRepository(settings).apply {
                closure.delegate = this
                closure.resolveStrategy = groovy.lang.Closure.DELEGATE_FIRST
                closure.call()
            }
            return this
        }
        throw MissingMethodException(name, this.javaClass, args)
    }

    @JvmName("groupKotlin")
    fun repository(name: String, action: ComponentRepository.() -> Unit) {
        repositories[name] = ComponentRepository(settings).apply(action)
    }

    fun repository(name: String, action: groovy.lang.Closure<*>) {
        val repo = ComponentRepository(settings)
        action.delegate = repo
        action.resolveStrategy = groovy.lang.Closure.DELEGATE_FIRST
        action.call()
        repositories[name] = repo
    }

    fun module(module: String) {
        this.module = module
    }

    fun path(path: String) {
        this.path = path
    }
}

class ComponentRepository(private val settings: Settings) {
    var dependencySubstitutionAction: (DependencySubstitutions.() -> Unit)? = null
    var gitConfig: GitConfig? = null

    @JvmName("groupKotlin")
    fun git(action: GitConfig.() -> Unit) {
        gitConfig = GitConfig(settings).apply(action)
    }

    fun git(action: groovy.lang.Closure<*>) {
        val config = GitConfig(settings)
        action.delegate = config
        action.resolveStrategy = groovy.lang.Closure.DELEGATE_FIRST
        action.call()
        gitConfig = config
    }

    fun dependencySubstitution(action: DependencySubstitutions.() -> Unit) {
        dependencySubstitutionAction = action
    }
}

class GitConfig(private val settings: Settings) {
    var url: String? = null
    var branch: String? = null
    var tag: String? = null
    var commit: String? = null
    var path: String? = null
    var credentials: GitCredentials? = null

    fun url(url: String) {
        this.url = url
    }

    fun branch(branch: String) {
        this.branch = branch
    }

    fun tag(tag: String) {
        this.tag = tag
    }

    fun commit(commit: String) {
        this.commit = commit
    }

    fun path(path: String) {
        this.path = path
    }

    @JvmName("groupKotlin")
    fun credentials(action: GitCredentials.() -> Unit) {
        credentials = GitCredentials(settings).apply(action)
    }

    fun credentials(action: groovy.lang.Closure<*>) {
        val creds = GitCredentials(settings)
        action.delegate = creds
        action.resolveStrategy = groovy.lang.Closure.DELEGATE_FIRST
        action.call()
        credentials = creds
    }
}

class GitCredentials(private val settings: Settings) {
    var username: String? = null
        get() = field ?: System.getProperty("git.username") ?: System.getenv("GIT_USERNAME")
    var password: String? = null
        get() = field ?: System.getProperty("git.password") ?: System.getenv("GIT_PASSWORD")

    var privateKeyPath: String? = null
        get() = field ?: System.getProperty("git.privateKeyPath") ?: System.getenv("GIT_PRIVATE_KEY_PATH")
    var passphrase: String? = null
        get() = field ?: System.getProperty("git.passphrase") ?: System.getenv("GIT_PASSPHRASE")
}
