package com.xiaopeng.xposed.speed.volume.module.service.managers.impls.sdvc

import com.xiaopeng.xposed.speed.volume.module.service.beans.GuavaEventSdvcLevel
import com.xiaopeng.xposed.speed.volume.module.service.beans.GuavaEventSpeedValue
import com.xiaopeng.xposed.speed.volume.module.service.managers.IRuntimeManager
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.slf4j.Logger
import org.slf4j.LoggerFactory

internal object SdvcGainManagerLevelChanged : (GuavaEventSdvcLevel) -> Unit, KoinComponent {

    private val mRuntimeManager: IRuntimeManager by inject()

    private val mLogger: Logger = LoggerFactory.getLogger(this.javaClass.simpleName)

    /**
     * 档位变化后按当前车速重算一次补偿量。
     *
     * 直接复用补偿量计算入口，而不是借助 EventBus 重发车速事件，避免语义上伪装成「收到了新车速」。
     */
    override fun invoke(level: GuavaEventSdvcLevel) {
        val speed: GuavaEventSpeedValue = mRuntimeManager.speed
        mLogger.debug("SdvcGainManagerLevelChanged:invoke: level={}, speed={}", level.value, speed.value)
        SdvcGainManagerSpeedChanged(speed = speed)
    }

}
