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

package com.xiaopeng.xposed.speed.volume.module.settings.commons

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
