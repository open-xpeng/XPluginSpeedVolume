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

package com.xiaopeng.xposed.speed.volume.managers.impls

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import androidx.core.content.pm.PackageInfoCompat
import com.xiaopeng.xposed.speed.volume.managers.IRuntimeManager
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class ImplRuntimeManager : IRuntimeManager, KoinComponent {

    private val mAppContext: Context by inject()

    override val wechatPackageInfo: PackageInfo by lazy {
        val packageManager: PackageManager = mAppContext.packageManager
        val packageInfo = packageManager.getPackageInfo(mAppContext.packageName, PackageManager.GET_META_DATA)
        return@lazy packageInfo
    }

    override val wechatVersionCode: Long by lazy {
        val packageInfo = wechatPackageInfo
        return@lazy PackageInfoCompat.getLongVersionCode(packageInfo)
    }

    override val wechatVersionName: String by lazy {
        val packageInfo = wechatPackageInfo
        return@lazy packageInfo.versionName.orEmpty()
    }

}
