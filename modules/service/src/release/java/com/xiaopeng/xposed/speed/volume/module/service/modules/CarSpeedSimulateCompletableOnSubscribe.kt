package com.xiaopeng.xposed.speed.volume.module.service.modules

import io.reactivex.rxjava3.core.CompletableEmitter
import io.reactivex.rxjava3.core.CompletableOnSubscribe

internal object  CarSpeedSimulateCompletableOnSubscribe: CompletableOnSubscribe {
    override fun subscribe(emitter: CompletableEmitter) {
        emitter.onComplete()
    }
}
