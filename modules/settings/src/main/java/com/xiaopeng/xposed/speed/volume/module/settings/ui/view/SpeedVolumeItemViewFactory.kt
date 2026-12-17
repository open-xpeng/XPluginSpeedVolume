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
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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
 * | 随速音量                                                   |
 * | 音量随车速自动变大变小，车速快就大声，车速慢就小声             |
 * |                                                           |
 * |            +------+------+------+--------+                |
 * |            | 关   | 弱   | 中   | 强     |                |
 * |            +------+------+------+--------+                |
 * +-----------------------------------------------------------+
 * ```
 *
 * ## 为什么必须 inflate 宿主 XML 而不是 `newInstance`
 *
 * 哨兵条目（`@id/soldier_level`）的样式来自 XML 里的 `style="@style/XList.Multiple"`：
 *
 * ```xml
 * <style name="XList.Multiple" parent="@style/XList">
 *     <item name="android:paddingBottom">@dimen/x_list_multiple_padding_bottom</item> <!-- 40dp -->
 *     <item name="android:layout_height">@dimen/x_list_multiple_height</item>         <!-- 212dp -->
 *     <item name="android:paddingStart">@dimen/x_list_multiple_padding_start</item>   <!-- 40dp -->
 *     <item name="android:paddingEnd">@dimen/x_list_multiple_padding_end</item>       <!-- 40dp -->
 *     <item name="list_multiple_type">normal</item>
 * </style>
 * ```
 *
 * `XListMultiple` 构造器用 `condition.obtainStyledAttributes(attributeSet, R.styleable.XListMultiple)`
 * 两参重载解析自定义属性，它**不会**套用 View 的 `defStyleAttr`/`defStyleRes`；而
 * `layout_height` / `paddingStart` 这类普通属性完全靠 `super(context, attributeSet, ...)` 解析。
 * 因此 `attributeSet == null` 时 style 里一个属性都拿不到 —— 这就是旧版
 * `newInstance(cls, context)` 高度退回 wrap、左右内边距归零、只能手写
 * `setPadding` + 固定 `LayoutParams` 硬凑的根因。
 *
 * 所以这里直接 inflate 宿主页面 `fragment_laboratory.xml`，把哨兵节点整个摘下来当模板，
 * 让宿主自己的 XML 解析器把 style / attrs / LayoutParams 全部解析好。
 *
 * ## 底部为什么重新建一份 `XTabLayout`
 *
 * 哨兵节点的 `app:list_multiple_bottom` 指向 `laboratory_list_multiple_action_segmented_level`，
 * 里面 `XTabLayout` 的 id 是 `@id/soldier_level_segment`。这个 id 属于宿主
 * `LaboratoryFragment`（它会对 `soldier_level_segment` 做 `findViewById` 并挂监听、
 * 调 `selectTab` / `setEnabled`）。若注入视图沿用同一个 id，宿主的操作会打到我们这份
 * 控件上（或反之），互相干扰。
 *
 * 因此底部保留哨兵的外层 `LinearLayout`（`match_parent` + `x_list_multiple_bottom_height`），
 * 但把里面的 `XTabLayout` 换成自建实例并赋予我们自己的 id `@id/x_list_action_segment`，
 * 视觉尺寸仍取宿主的 `x_list_multiple_bottom_width` / `_height`，与哨兵一致。
 *
 * ## 反射说明
 *
 * `XListMultiple` / `XTabLayout` / `XTabLayout.OnTabChangeListener` 只存在于宿主
 * `settings.apk` 内部，不在编译期依赖 `io.github.xpeng:xui` 中，因此全部走反射；
 * 监听接口用动态代理实现。
 */
internal class SpeedVolumeItemViewFactory : KoinComponent {

    private val mLogger: Logger = LoggerFactory.getLogger(this.javaClass.simpleName)

    private val mSpeedVolumeManager: ISpeedVolumeManager by inject()

    /**
     * 构建条目并挂载档位切换监听，返回值可直接加入宿主页面容器。
     *
     * 整体包 try/catch：本类运行在宿主主线程的 `initView` 路径上，任何未捕获异常都会
     * 直接导致宿主设置 app 崩溃。失败时返回 null，由调用方放弃注入。
     */
    fun create(context: Context): View? {
        return try {
            createCatching(context)
        } catch (e: Throwable) {
            mLogger.error("SpeedVolumeItemViewFactory:create failed", e)
            null
        }
    }

    private fun createCatching(context: Context): View {
        val entryItem: View = createLayout(context)

        val tabLayout: View = entryItem.findViewById(context.findHostId("x_list_action_segment"))
            ?: error("SpeedVolumeItemViewFactory:create x_list_action_segment not found")

        XposedHelpers.callMethod(tabLayout, "addTab", "关" as CharSequence)
        XposedHelpers.callMethod(tabLayout, "addTab", "弱" as CharSequence)
        XposedHelpers.callMethod(tabLayout, "addTab", "中" as CharSequence)
        XposedHelpers.callMethod(tabLayout, "addTab", "强" as CharSequence)

        setLevelChangeListener(tabLayout)

        // 必须等 View 完成第一次测量后再恢复选中态。
        //
        // XTabLayout.selectTab() 内部经 moveIndicatorTo() 到 getTabViewStart()/getTabViewEnd()，
        // 这两个方法开头就是「下标非法或 getWidth() <= 0 时直接返回 0」。
        // inflate 完立刻调用时 getWidth() 尚为 0，指示器会被算到左边缘。
        //
        // 注意：这个 lambda 在消息队列中执行，不受 create() 的 try/catch 保护，需自行包一层。
        entryItem.post {
            try {
                XposedHelpers.callMethod(tabLayout, "selectTab", mSpeedVolumeManager.getLevel())
                mLogger.info("SpeedVolumeItemViewFactory:create level tab restored")
            } catch (e: Throwable) {
                mLogger.error("SpeedVolumeItemViewFactory:create restore level tab failed", e)
            }
        }

        mLogger.info("SpeedVolumeItemViewFactory:create level switch ready")
        return entryItem
    }

    /**
     * 从宿主 `fragment_laboratory.xml` 摘出哨兵节点作为模板，改写文案并重建底部分段条。
     */
    private fun createLayout(context: Context): View {
        val hostLayoutId: Int = context.findHostLayout("fragment_laboratory")
        require(hostLayoutId != 0) { "SpeedVolumeItemViewFactory:createLayout fragment_laboratory not found" }

        // 不 attach 到任何窗口，纯粹借宿主的 XML 解析器把 style / attrs / LayoutParams 解析出来
        val hostRoot: View = LayoutInflater.from(context).inflate(hostLayoutId, null, false)

        val template: View = hostRoot.findViewById(context.findHostId("soldier_level"))
            ?: error("SpeedVolumeItemViewFactory:createLayout soldier_level not found")

        // 从整页里摘下来，后续直接挂到实验室页容器末尾
        (template.parent as? ViewGroup)?.removeView(template)

        XposedHelpers.callMethod(template, "setText", "随速音量")
        XposedHelpers.callMethod(template, "setTextSub", "音量随车速自动变大变小，车速快就大声，车速慢就小声")

        // 哨兵节点在 XML 里是「上半卡」背景（仅上两角圆角），与下方 XListTwo 拼成整卡；
        // 我们是独立条目，改回整卡背景。
        template.setBackgroundResource(context.findHostDrawable("x_list_item_selector"))

        rebuildBottomSegment(context, template)

        return template
    }

    /**
     * 重建底部分段条：外层沿用哨兵的 `LinearLayout`，内部 `XTabLayout` 换成我们自己的实例。
     *
     * 哨兵节点的底部在 `XListMultiple` 构造期就已经按 `app:list_multiple_bottom` inflate 完毕
     * （`laboratory_list_multiple_action_segmented_level`），因此直接找到其父容器、
     * 移除其中的旧 `XTabLayout`（id 为 `soldier_level_segment`，会撞宿主），
     * 再塞入自建实例。
     *
     * 若宿主布局变动导致找不到旧容器，直接抛错（不做兜底）。
     */
    private fun rebuildBottomSegment(context: Context, entryItem: View) {
        val oldTab: View = entryItem.findViewById(context.findHostId("soldier_level_segment"))
            ?: error("SpeedVolumeItemViewFactory:rebuildBottomSegment soldier_level_segment not found")

        val bottomContainer: ViewGroup = oldTab.parent as? ViewGroup
            ?: error("SpeedVolumeItemViewFactory:rebuildBottomSegment soldier_level_segment has no ViewGroup parent")

        bottomContainer.removeAllViews()

        bottomContainer.addView(createTabLayout(context))
    }

    /**
     * 创建带宿主默认样式（`@style/XTabLayoutAppearance`）的 `XTabLayout`。
     *
     * `XTabLayout(context)` 构造器内部会回落到 `R.style.XTabLayoutAppearance`，
     * 因此背景、文字色、指示器宽度比例等都与宿主原生一致。
     */
    private fun createTabLayout(context: Context): View {
        val tabLayoutClass: Class<*> = XposedHelpers.findClass("com.xiaopeng.xui.widget.XTabLayout", context.classLoader)
        val tabLayout: View = XposedHelpers.newInstance(tabLayoutClass, context) as View

        tabLayout.id = context.findHostId("x_list_action_segment")

        val params: LinearLayout.LayoutParams = LinearLayout.LayoutParams(
            context.findHostDimen("x_list_multiple_bottom_width"),
            context.findHostDimen("x_list_multiple_bottom_height"),
        )
        tabLayout.layoutParams = params

        return tabLayout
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
                    try {
                        onTabChangeEnd(requireNotNull(args) { "SpeedVolumeItemViewFactory:invoke onTabChangeEnd args null" })
                    } catch (e: Throwable) {
                        // 回调在宿主主线程上被调用，抛出去会直接搞崩设置 app
                        mLogger.error("SpeedVolumeItemViewFactory:invoke onTabChangeEnd failed", e)
                    }
                    null
                }
                "equals"               -> proxy === args?.firstOrNull()
                "hashCode"             -> System.identityHashCode(proxy)
                "toString"             -> HANDLER_NAME
                else                   -> error("SpeedVolumeItemViewFactory:invoke unexpected method=${method.name}")
            }
        }

    }

    /**
     * 回调签名：`onTabChangeEnd(XTabLayout tabLayout, int index, boolean animated, boolean fromUser)`。
     *
     * 只处理用户真实点击。组装条目时调用的 `selectTab(level)` 恢复选中态同样会触发该回调
     * （`fromUser == false`），若不判断会把读到的值原样写回。
     */
    private fun onTabChangeEnd(args: Array<out Any?>) {
        val isFromUser: Boolean = args[3] as Boolean
        if (!isFromUser) {
            // 程序化调用（如组装时 selectTab 恢复选中态）不落库，属正常路径
            mLogger.debug("SpeedVolumeItemViewFactory:onTabChangeEnd ignore programmatic call")
            return
        }

        val level: Int = args[1] as Int
        // 取值范围校验由 ISpeedVolumeManager 统一负责
        mSpeedVolumeManager.setLevel(level)
        mLogger.info("SpeedVolumeItemViewFactory:onTabChangeEnd level={}", level)
    }

    private companion object {

        const val LISTENER_CLASS_NAME: String = "com.xiaopeng.xui.widget.XTabLayout\$OnTabChangeListener"

        const val HANDLER_NAME: String = "LevelTabChangeHandler"

    }

}
