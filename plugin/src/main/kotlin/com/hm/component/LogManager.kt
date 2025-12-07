package com.hm.component

import org.gradle.api.logging.Logger
import org.gradle.api.logging.Logging

enum class LogLevel {
    DEBUG, INFO, WARN, ERROR
}

/**
 * 日志
 */
object LogManager {

    private val logger: Logger = Logging.getLogger("ComponentPlugin")

    private const val LOG_ENABLED_KEY = "COMPONENT_PLUGIN_LOG_ENABLED"
    private const val LOG_LEVEL_KEY = "COMPONENT_PLUGIN_LOG_LEVEL"

    /**
     * 检查日志是否启用
     */
    private val isEnabled: Boolean
        get() = System.getenv(LOG_ENABLED_KEY)?.toBoolean() == true ||
                System.getProperty("com.hm.component.plugin.logging.enabled")?.toBoolean() == true

    /**
     * 获取当前日志级别
     */
    private val currentLevel: LogLevel
        get() {
            val levelStr = System.getenv(LOG_LEVEL_KEY)
                ?: System.getProperty("com.hm.component.plugin.logging.level") ?: "INFO"
            return try {
                LogLevel.valueOf(levelStr.uppercase())
            } catch (e: IllegalArgumentException) {
                LogLevel.INFO
            }
        }

    fun debug(message: String, vararg args: Any?) {
        if (isEnabled && LogLevel.DEBUG >= currentLevel) {
            logger.debug(formatMessage(message), *args)
        }
    }

    fun info(message: String, vararg args: Any?) {
        if (isEnabled && LogLevel.INFO >= currentLevel) {
            logger.info(formatMessage(message), *args)
        }
    }

    fun warn(message: String, vararg args: Any?) {
        if (isEnabled && LogLevel.WARN >= currentLevel) {
            logger.warn(formatMessage(message), *args)
        }
    }

    fun error(message: String, vararg args: Any?) {
        if (isEnabled && LogLevel.ERROR >= currentLevel) {
            logger.error(formatMessage(message), *args)
        }
    }

    fun error(message: String, throwable: Throwable) {
        if (isEnabled && LogLevel.ERROR >= currentLevel) {
            logger.error(formatMessage(""), throwable)
        }
    }

    /**
     * 格式化日志消息
     */
    private fun formatMessage(message: String): String {
        return "[ComponentPlugin] $message"
    }
}
