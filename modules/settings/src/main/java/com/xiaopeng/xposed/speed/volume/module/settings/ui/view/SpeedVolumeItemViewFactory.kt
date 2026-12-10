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

package com.xiaopeng.xposed.speed.volume.module.settings.ui.view

import android.content.Context
import android.view.View
import android.view.ViewStub
import android.widget.LinearLayout
import com.xiaopeng.xposed.speed.volume.module.settings.commons.extensions.findHostDimen
import com.xiaopeng.xposed.speed.volume.module.settings.commons.extensions.findHostDrawable
import com.xiaopeng.xposed.speed.volume.module.settings.commons.extensions.findHostId
import com.xiaopeng.xposed.speed.volume.module.settings.commons.extensions.findHostLayout
import com.xiaopeng.xposed.speed.volume.module.settings.managers.ISpeedVolumeManager
import de.robv.android.xposed.XposedHelpers
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Method
import java.lang.reflect.Proxy

/**
 * 「随速音量」条目视图构建器。
 *
 * 产出与宿主原生条目完全同构的一段 UI：
 *
 * ```
 * +-----------------------------------------------------------+
 * | Speed Volume                                              |
 * | Volume follows vehicle speed: louder when faster,         |
 * | quieter when slower.                                      |
 * |                                                           |
 * |            +------+------+------+--------+                |
 * |            | OFF  | LOW  | MID  | HIGH   |                |
 * |            +------+------+------+--------+                |
 * +-----------------------------------------------------------+
 * ```
 *
 * 控件全部取自宿主：反射创建 `XListMultiple` 并配置成 `@style/XList.Multiple.Two`
 * （标题上、说明下），底部 ViewStub 填充 `x_list_multiple_action_segmented` 分段容器。
 *
 * 这些控件与 `XTabLayout.OnTabChangeListener` 接口都只存在于宿主 `settings.apk` 内部，
 * 不在编译期依赖 `io.github.xpeng:xui` 中，因此全部走反射；监听接口用动态代理实现。
 */
internal class SpeedVolumeItemViewFactory : KoinComponent {

    private val mLogger: Logger = LoggerFactory.getLogger(this.javaClass.simpleName)

    private val mSpeedVolumeManager: ISpeedVolumeManager by inject()

    /**
     * 构建条目并挂载档位切换监听，返回值可直接加入宿主页面容器。
     */
    fun create(context: Context): View {
        val entryItem: View = createLayout(context)

        val tabLayout: View? = entryItem.findViewById(context.findHostId("x_list_action_segment"))
        if (tabLayout == null) {
            mLogger.error("SpeedVolumeItemViewFactory:create x_list_action_segment not found, level switch disabled")
            return entryItem
        }

        XposedHelpers.callMethod(tabLayout, "addTab", "关" as CharSequence)
        XposedHelpers.callMethod(tabLayout, "addTab", "弱" as CharSequence)
        XposedHelpers.callMethod(tabLayout, "addTab", "中" as CharSequence)
        XposedHelpers.callMethod(tabLayout, "addTab", "强" as CharSequence)

        XposedHelpers.callMethod(tabLayout, "selectTab", mSpeedVolumeManager.getLevel())
        setLevelChangeListener(tabLayout)

        mLogger.info("SpeedVolumeItemViewFactory:create level switch ready")
        return entryItem
    }

    /**
     * 标题 + 说明 + 底部分段容器。
     */
    private fun createLayout(context: Context): View {
        val listMultipleClass: Class<*> = XposedHelpers.findClass("com.xiaopeng.xui.widget.XListMultiple", context.classLoader)
        val entryItem: View = XposedHelpers.newInstance(listMultipleClass, context) as View

        XposedHelpers.callMethod(entryItem, "setText", "随速音量")
        XposedHelpers.callMethod(entryItem, "setTextSub", "音量随车速自动变大变小，车速快就大声，车速慢就小声")

        entryItem.setBackgroundResource(context.findHostDrawable("x_list_item_selector"))
        entryItem.setPadding(context.findHostDimen("x_list_multiple_padding_start"), 0, context.findHostDimen("x_list_multiple_padding_end"), context.findHostDimen("x_list_multiple_padding_bottom"))

        val itemLayoutParams: LinearLayout.LayoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, context.findHostDimen("x_list_multiple_two_height"))
        itemLayoutParams.topMargin = context.findHostDimen("padding_normal")
        entryItem.layoutParams = itemLayoutParams

        // 底部分段容器：填充宿主 x_list_multiple_action_segmented，其内含 XTabLayout
        val bottomViewStub: ViewStub? = entryItem.findViewById(context.findHostId("x_list_bottom")) as? ViewStub
        if (bottomViewStub == null) {
            mLogger.error("SpeedVolumeItemViewFactory:createLayout x_list_bottom stub not found")
            return entryItem
        }

        bottomViewStub.layoutResource = context.findHostLayout("x_list_multiple_action_segmented")
        bottomViewStub.inflate()

        return entryItem
    }

    /**
     * 挂载分段切换监听。
     *
     * `XTabLayout.OnTabChangeListener` 只存在于宿主内部，无法在编译期实现，
     * 因此按类名取出接口后用 `Proxy` 动态生成实现。
     */
    private fun setLevelChangeListener(tabLayout: View) {
        val listenerInterface: Class<*> = XposedHelpers.findClass(LISTENER_CLASS_NAME, tabLayout.javaClass.classLoader)

        val listener: Any = Proxy.newProxyInstance(listenerInterface.classLoader, arrayOf(listenerInterface), LevelTabChangeHandler())

        tabLayout.javaClass.getMethod("setOnTabChangeListener", listenerInterface).invoke(tabLayout, listener)
    }

    /**
     * 宿主分段切换回调的代理实现。
     *
     * 必须显式处理 `Object` 的 `equals` / `hashCode` / `toString`：一旦代理对象被放进 hash 容器
     * 或被打日志，落到兜底分支返回 `null` 会在基本类型拆箱时抛 NPE。
     */
    private inner class LevelTabChangeHandler : InvocationHandler {

        override fun invoke(proxy: Any?, method: Method, args: Array<out Any?>?): Any? {
            return when (method.name) {
                "onInterceptTabChange" -> false
                "onTabChangeStart"     -> null
                "onTabChangeEnd"       -> {
                    onTabChangeEnd(args)
                    null
                }
                "equals"               -> proxy === args?.firstOrNull()
                "hashCode"             -> System.identityHashCode(proxy)
                "toString"             -> HANDLER_NAME
                else                   -> {
                    mLogger.error("SpeedVolumeItemViewFactory:invoke unexpected method={}, args={}", method.name, args?.size ?: 0)
                    null
                }
            }
        }

    }

    /**
     * 回调签名：`onTabChangeEnd(XTabLayout tabLayout, int index, boolean animated, boolean fromUser)`。
     *
     * 只处理用户真实点击。组装条目时调用的 `selectTab(level)` 恢复选中态同样会触发该回调
     * （`fromUser == false`），若不判断会把读到的值原样写回。
     */
    private fun onTabChangeEnd(args: Array<out Any?>?) {
        if (args == null || args.size < ARGS_SIZE_ON_TAB_CHANGE_END) {
            mLogger.error("SpeedVolumeItemViewFactory:onTabChangeEnd unexpected args, args={}", args?.size ?: 0)
            return
        }

        val isFromUser: Boolean = args[ARGS_INDEX_FROM_USER] as? Boolean ?: false
        if (!isFromUser) {
            // 程序化调用（如组装时 selectTab 恢复选中态）不落库，属正常路径
            mLogger.debug("SpeedVolumeItemViewFactory:onTabChangeEnd ignore programmatic call")
            return
        }

        val level: Any? = args[ARGS_INDEX_INDEX]
        if (level !is Int) {
            mLogger.error("SpeedVolumeItemViewFactory:onTabChangeEnd unexpected index type, value={}", level)
            return
        }

        // 取值范围校验由 ISpeedVolumeManager 统一负责
        mSpeedVolumeManager.setLevel(level)
        mLogger.info("SpeedVolumeItemViewFactory:onTabChangeEnd level={}", level)
    }

    private companion object {

        const val LISTENER_CLASS_NAME: String = "com.xiaopeng.xui.widget.XTabLayout\$OnTabChangeListener"

        const val HANDLER_NAME: String = "LevelTabChangeHandler"

        /** `onTabChangeEnd(XTabLayout, int index, boolean animated, boolean fromUser)` 的参数个数。 */
        const val ARGS_SIZE_ON_TAB_CHANGE_END: Int = 4

        const val ARGS_INDEX_INDEX: Int = 1

        const val ARGS_INDEX_FROM_USER: Int = 3

    }

}
