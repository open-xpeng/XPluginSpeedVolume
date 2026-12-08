package com.xiaopeng.xposed.speed.volume.module.service.managers.impls.sdvc

import com.xiaopeng.xposed.speed.volume.module.service.beans.GuavaEventSdvcLevel
import org.koin.core.component.KoinComponent

internal object SdvcGainManagerLevelChanged : (GuavaEventSdvcLevel) -> Unit, KoinComponent {
    override fun invoke(level: GuavaEventSdvcLevel) {
        TODO("Not yet implemented")
    }
}
