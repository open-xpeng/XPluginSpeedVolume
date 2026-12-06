package com.xiaopeng.xposed.speed.volume.module.instrument.commons

import de.robv.android.xposed.XC_MethodHook
import org.slf4j.Logger
import org.slf4j.LoggerFactory

internal open class XC_MethodHookSafe: XC_MethodHook() {

    private val mLogger: Logger = LoggerFactory.getLogger(this.javaClass.simpleName)

    final override fun beforeHookedMethod(param: MethodHookParam) {
        super.beforeHookedMethod(param)
        try {
            beforeHookedMethodCatching(param)
        } catch (e: Throwable) {
            mLogger.error("XC_MethodHookSafe:beforeHookedMethod", e)
        }
    }

    open fun beforeHookedMethodCatching(param: MethodHookParam) {

    }

    final override fun afterHookedMethod(param: MethodHookParam) {
        super.afterHookedMethod(param)
        try {
            afterHookedMethodCatching(param)
        } catch (e: Throwable) {
            mLogger.error("XC_MethodHookSafe:afterHookedMethodCatching", e)
        }
    }

    open fun afterHookedMethodCatching(param: MethodHookParam) {

    }


}
