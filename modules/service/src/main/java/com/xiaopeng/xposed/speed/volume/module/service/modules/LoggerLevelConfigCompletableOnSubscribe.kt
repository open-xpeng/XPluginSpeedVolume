package com.xiaopeng.xposed.speed.volume.module.service.modules

import ch.qos.logback.classic.Level
import ch.qos.logback.classic.LoggerContext
import io.reactivex.rxjava3.core.CompletableEmitter
import io.reactivex.rxjava3.core.CompletableOnSubscribe
import org.koin.core.component.KoinComponent
import org.slf4j.LoggerFactory

internal object LoggerLevelConfigCompletableOnSubscribe : CompletableOnSubscribe, KoinComponent {
    override fun subscribe(emitter: CompletableEmitter) {
        val loggerContext: LoggerContext = LoggerFactory.getILoggerFactory() as LoggerContext

        loggerContext.getLogger(CarSpeedMonitorCompletableOnSubscribe::class.java.simpleName).level = Level.WARN

        emitter.onComplete()
    }
}
