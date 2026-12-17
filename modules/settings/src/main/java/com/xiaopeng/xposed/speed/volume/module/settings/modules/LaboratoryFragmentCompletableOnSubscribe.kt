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

package com.xiaopeng.xposed.speed.volume.module.settings.modules

import android.content.Context
import android.view.View
import android.view.ViewGroup
import com.xiaopeng.xposed.speed.volume.module.settings.commons.XC_MethodHookSafe
import com.xiaopeng.xposed.speed.volume.module.settings.commons.extensions.findHostId
import com.xiaopeng.xposed.speed.volume.module.settings.ui.view.SpeedVolumeItemViewFactory
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedHelpers
import io.reactivex.rxjava3.core.CompletableEmitter
import io.reactivex.rxjava3.core.CompletableOnSubscribe
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.slf4j.Logger
import org.slf4j.LoggerFactory

/**
 * 注入点：`com.xiaopeng.car.settingslibrary.ui.fragment.LaboratoryFragment#initView(View)`。
 *
 * 小鹏实验室页面（fragment_laboratory.xml）根节点是 `@id/layout_laboratory` 的 XScrollView，
 * 其唯一子容器为垂直 XLinearLayout。本 Hook 在 initView 完成后以「独立条目」方式
 * （方案 B）向该容器末尾追加一个「随速音量」条目。
 *
 * 条目本身不参与宿主 `checkShowOrHidden()/refreshAllView()` 的可见性联动，
 * 即使整车没有任何实验功能开放，入口也始终可见。
 *
 * 职责边界：本类只做「定位宿主控件 + 挂载注入」（hook 的事），
 * 条目视图构建交给 [SpeedVolumeItemViewFactory]，档位读写交给
 * [com.xiaopeng.xposed.speed.volume.module.settings.managers.ISpeedVolumeManager]。
 */
internal object LaboratoryFragmentCompletableOnSubscribe : CompletableOnSubscribe, KoinComponent {

    private val mLogger: Logger = LoggerFactory.getLogger(this.javaClass.simpleName)

    private val mAppContext: Context by inject()

    private val mItemViewFactory: SpeedVolumeItemViewFactory by inject()

    private var mHookHandle: XC_MethodHook.Unhook? = null

    override fun subscribe(emitter: CompletableEmitter) {
        if (mHookHandle != null) {
            emitter.onComplete()
            return
        }

        mHookHandle = XposedHelpers.findAndHookMethod("com.xiaopeng.car.settingslibrary.ui.fragment.LaboratoryFragment", mAppContext.classLoader, "initView", View::class.java, mInitViewMethodHook)
        mLogger.info("LaboratoryFragmentCompletableOnSubscribe:initView hooked")
        emitter.onComplete()
    }

    private val mInitViewMethodHook: XC_MethodHookSafe = object : XC_MethodHookSafe() {

        override fun afterHookedMethodCatching(param: MethodHookParam) {
            val fragmentView: View = param.args.getOrNull(0) as View
            val context: Context = fragmentView.context

            val scrollView: ViewGroup? = fragmentView.findViewById(context.findHostId("layout_laboratory"))
            if (scrollView == null) {
                mLogger.error("LaboratoryFragmentCompletableOnSubscribe:layout_laboratory not found, injection aborted")
                return
            }

            val contentLayout: ViewGroup? = scrollView.getChildAt(0) as? ViewGroup
            if (contentLayout == null) {
                mLogger.error("LaboratoryFragmentCompletableOnSubscribe:layout_laboratory child is not ViewGroup, childCount={}", scrollView.childCount)
                return
            }

            val entryItem: View? = mItemViewFactory.create(context)
            if (entryItem == null) {
                mLogger.error("LaboratoryFragmentCompletableOnSubscribe:speed volume entry create failed, injection aborted")
                return
            }

            contentLayout.addView(entryItem)

            mLogger.info("LaboratoryFragmentCompletableOnSubscribe:speed volume entry injected")
        }

    }

}
