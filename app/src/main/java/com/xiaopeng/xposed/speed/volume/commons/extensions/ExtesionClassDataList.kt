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

package com.xiaopeng.xposed.speed.volume.commons.extensions

import org.luckypray.dexkit.result.ClassData
import org.luckypray.dexkit.result.ClassDataList

fun ClassDataList.singleAndDebug(tag: String): ClassData {
    if (size == 1) {
        return single()
    }
    val mLogger: org.slf4j.Logger = org.slf4j.LoggerFactory.getLogger(this.javaClass.simpleName)
    mLogger.debug("ClassDataList:singleAndDebug: tag={} size={}", tag, size)
    this.forEachIndexed { index: Int, data: ClassData ->
        mLogger.debug("ClassDataList:singleAndDebug: tag={} index={}, data={}", tag, index, data)
    }
    return single()
}
