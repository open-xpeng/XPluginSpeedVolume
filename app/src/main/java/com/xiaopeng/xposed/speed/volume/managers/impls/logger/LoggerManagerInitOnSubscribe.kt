/*
 * Copyright 2026 OpenXpeng
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.xiaopeng.xposed.speed.volume.managers.impls.logger

import android.content.Context
import android.os.Process
import ch.qos.logback.classic.Level
import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.LoggerContext
import ch.qos.logback.classic.android.LogcatAppender
import ch.qos.logback.classic.encoder.PatternLayoutEncoder
import ch.qos.logback.classic.filter.LevelFilter
import ch.qos.logback.classic.filter.ThresholdFilter
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.UnsynchronizedAppenderBase
import ch.qos.logback.core.rolling.RollingFileAppender
import ch.qos.logback.core.rolling.SizeAndTimeBasedRollingPolicy
import ch.qos.logback.core.spi.FilterReply
import ch.qos.logback.core.util.FileSize
import ch.qos.logback.core.util.OptionHelper
import com.xiaopeng.xposed.speed.volume.BuildConfig
import de.robv.android.xposed.XposedBridge
import com.xiaopeng.xposed.speed.volume.commons.wrappers.CompletableOnSubscribeWrapper
import io.reactivex.rxjava3.core.CompletableEmitter
import org.apache.commons.io.FileUtils
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.slf4j.LoggerFactory
import java.io.File
import java.util.Locale

class LoggerManagerInitOnSubscribe : CompletableOnSubscribeWrapper, KoinComponent {

    private val mAppContext: Context by inject()

    private val mProcessName: String by lazy { String.format(Locale.ENGLISH, "%05d", Process.myPid()) }

    private companion object {
        private const val CACHE_DIR_EXTERNAL = "logs/xplugin/speed_volume"
        private const val CACHE_DIR_FALLBACK = "/data/local/tmp/xplugin-speed-volume"
    }

    override fun subscribe(emitter: CompletableEmitter) {
        val loggerContext: LoggerContext = LoggerFactory.getILoggerFactory() as LoggerContext
        loggerContext.reset()
        loggerContext.putProperty("CACHE_DIR", resolveCacheDir().absolutePath)
        loggerContext.putProperty("PROCESS_ID", mProcessName)

        val logger: Logger = loggerContext.getLogger("ROOT")

        // Logcat
        val logcatAppender = initSlf4JLogCat()
        val logcatFilter = LevelFilter()
        logcatFilter.setLevel(Level.DEBUG)
        logcatFilter.onMatch = FilterReply.ACCEPT
        logcatFilter.onMismatch = FilterReply.DENY
        logcatAppender.addFilter(logcatFilter)
        logger.addAppender(logcatAppender)

        // Xposed
        if (false) {
            val xposedAppender = initSlf4JXposed()
            val xposedFilter = LevelFilter()
            xposedFilter.setLevel(Level.DEBUG)
            xposedFilter.onMatch = FilterReply.ACCEPT
            xposedFilter.onMismatch = FilterReply.DENY
            xposedAppender.addFilter(xposedFilter)
            logger.addAppender(xposedAppender)
        }

        // File
        val fileAppender = initSlf4JFile()
        val fileFilter = LevelFilter()
        fileFilter.setLevel(Level.DEBUG)
        fileFilter.onMatch = FilterReply.ACCEPT
        fileFilter.onMismatch = FilterReply.DENY
        fileAppender.addFilter(fileFilter)
        logger.addAppender(fileAppender)

        // File Error
        val fileErrorAppender = initSlf4JFileError()
        val errorThresholdFilter = ThresholdFilter()
        errorThresholdFilter.setLevel(Level.ERROR.levelStr)
        errorThresholdFilter.start()
        fileErrorAppender.addFilter(errorThresholdFilter)
        logger.addAppender(fileErrorAppender)

        logger.level = if (BuildConfig.DEBUG) Level.DEBUG else Level.INFO
        logger.isAdditive = false

        emitter.onComplete()
    }

    /**
     * CarService 是 directBootAware 的系统应用，开机早期 externalCacheDir 可能不可用，
     * 这里逐级降级，避免 file appender 静默失效导致现场无法排障。
     */
    private fun resolveCacheDir(): File {
        val externalDir = mAppContext.externalCacheDir
        val externalCandidate = if (externalDir == null) null else File(externalDir, CACHE_DIR_EXTERNAL)
        val candidates = listOfNotNull(externalCandidate, File(CACHE_DIR_FALLBACK))
        for (candidate in candidates) {
            val prepared = runCatching {
                FileUtils.forceMkdir(candidate)
                candidate
            }.getOrNull()
            if (prepared != null) {
                return prepared
            }
        }
        return File(CACHE_DIR_FALLBACK)
    }

    private fun initSlf4JLogCat(): LogcatAppender {
        val loggerContext: LoggerContext = LoggerFactory.getILoggerFactory() as LoggerContext

        val patternLayout = PatternLayoutEncoder()
        patternLayout.context = loggerContext
        patternLayout.pattern = OptionHelper.substVars($$"[XPluginSpeedVolume] %-41(%F:%L) [${PROCESS_ID}:%-26thread] %m%n", loggerContext)
        patternLayout.charset = Charsets.UTF_8
        patternLayout.start()

        val logcatAppender = LogcatAppender()
        logcatAppender.context = loggerContext
        logcatAppender.encoder = patternLayout
        logcatAppender.start()
        return logcatAppender
    }

    private fun initSlf4JXposed(): LoggerLog4jAppender {
        val loggerContext: LoggerContext = LoggerFactory.getILoggerFactory() as LoggerContext

        val patternLayout = PatternLayoutEncoder()
        patternLayout.context = loggerContext
        patternLayout.pattern = OptionHelper.substVars($$"[XPluginSpeedVolume] [%-5level] [${PROCESS_ID}:%-26thread] %m%n", loggerContext)
        patternLayout.charset = Charsets.UTF_8
        patternLayout.start()

        val logcatAppender = LoggerLog4jAppender()
        logcatAppender.context = loggerContext
        logcatAppender.encoder = patternLayout
        logcatAppender.start()
        return logcatAppender
    }

    private fun initSlf4JFile(): RollingFileAppender<ILoggingEvent> {
        val loggerContext: LoggerContext = LoggerFactory.getILoggerFactory() as LoggerContext
        FileUtils.forceMkdir(File(loggerContext.getProperty("CACHE_DIR")))

        val patternLayout = PatternLayoutEncoder()
        patternLayout.context = loggerContext
        patternLayout.pattern = OptionHelper.substVars($$"%d{yyyy-MM-dd HH:mm:ss.SSS} [${PROCESS_ID}:%-26thread] [%5p] - %m%n", loggerContext)
        patternLayout.charset = Charsets.UTF_8
        patternLayout.start()

        val rollingPolicy = SizeAndTimeBasedRollingPolicy<ILoggingEvent>()
        rollingPolicy.context = loggerContext
        rollingPolicy.fileNamePattern = OptionHelper.substVars($$"${CACHE_DIR}/%d{yyyy-MM-dd_HH}.%i.log", loggerContext)
        rollingPolicy.maxHistory = 24
        rollingPolicy.isCleanHistoryOnStart = true
        rollingPolicy.setTotalSizeCap(FileSize.valueOf("300MB"))
        rollingPolicy.setMaxFileSize(FileSize.valueOf("10MB"))

        val fileAppender = RollingFileAppender<ILoggingEvent>()
        fileAppender.context = loggerContext
        fileAppender.encoder = patternLayout
        fileAppender.rollingPolicy = rollingPolicy
        rollingPolicy.setParent(fileAppender)
        rollingPolicy.start()
        fileAppender.start()
        return fileAppender
    }

    private fun initSlf4JFileError(): RollingFileAppender<ILoggingEvent> {
        val loggerContext: LoggerContext = LoggerFactory.getILoggerFactory() as LoggerContext
        FileUtils.forceMkdir(File(loggerContext.getProperty("CACHE_DIR")))

        val patternLayout = PatternLayoutEncoder()
        patternLayout.context = loggerContext
        patternLayout.pattern = OptionHelper.substVars($$"%d{yyyy-MM-dd HH:mm:ss.SSS} [${PROCESS_ID}:%-26thread] [%5p] - %m%n", loggerContext)
        patternLayout.charset = Charsets.UTF_8
        patternLayout.start()

        val rollingPolicy = SizeAndTimeBasedRollingPolicy<ILoggingEvent>()
        rollingPolicy.context = loggerContext
        rollingPolicy.fileNamePattern = OptionHelper.substVars($$"${CACHE_DIR}/%d{yyyy-MM-dd}.error.%i.log", loggerContext)
        rollingPolicy.maxHistory = 2
        rollingPolicy.isCleanHistoryOnStart = true
        rollingPolicy.setTotalSizeCap(FileSize.valueOf("100MB"))
        rollingPolicy.setMaxFileSize(FileSize.valueOf("10MB"))

        val fileAppender = RollingFileAppender<ILoggingEvent>()
        fileAppender.context = loggerContext
        fileAppender.encoder = patternLayout
        fileAppender.rollingPolicy = rollingPolicy
        rollingPolicy.setParent(fileAppender)
        rollingPolicy.start()
        fileAppender.start()
        return fileAppender
    }

    private class LoggerLog4jAppender : UnsynchronizedAppenderBase<ILoggingEvent>() {

        var encoder: PatternLayoutEncoder? = null

        override fun start() {
            if (this.encoder == null || this.encoder!!.layout == null) {
                addError("No layout set for the appender named [${this.name}].")
                return
            }
            super.start()
        }

        override fun append(event: ILoggingEvent) {
            if (!isStarted) {
                return
            }
            val encoder: PatternLayoutEncoder = this.encoder ?: return

            when (event.level.levelInt) {
                Level.ALL_INT   -> XposedBridge.log(encoder.layout.doLayout(event))
                Level.TRACE_INT -> XposedBridge.log(encoder.layout.doLayout(event))
                Level.DEBUG_INT -> XposedBridge.log(encoder.layout.doLayout(event))
                Level.INFO_INT  -> XposedBridge.log(encoder.layout.doLayout(event))
                Level.WARN_INT  -> XposedBridge.log(encoder.layout.doLayout(event))
                Level.ERROR_INT -> XposedBridge.log(encoder.layout.doLayout(event))
                Level.OFF_INT   -> Unit
                else            -> Unit
            }
        }
    }

}
