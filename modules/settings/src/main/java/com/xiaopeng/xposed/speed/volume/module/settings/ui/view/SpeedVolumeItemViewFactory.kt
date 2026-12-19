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

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.DrawableContainer
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.view.View
import android.view.ViewGroup
import android.view.ViewStub
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.xiaopeng.xposed.speed.volume.module.settings.commons.extensions.findHostDimen
import com.xiaopeng.xposed.speed.volume.module.settings.commons.extensions.findHostDrawable
import com.xiaopeng.xposed.speed.volume.module.settings.commons.extensions.findHostId
import com.xiaopeng.xposed.speed.volume.module.settings.commons.extensions.findHostLayout
import com.xiaopeng.xposed.speed.volume.module.settings.commons.extensions.findHostStyle
import com.xiaopeng.xposed.speed.volume.module.settings.managers.ISpeedVolumeManager
import com.xiaopeng.xui.widget.XLinearLayout
import com.xiaopeng.xui.widget.XListMultiple
import com.xiaopeng.xui.widget.XTabLayout
import org.joor.Reflect
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

@Suppress("DEPRECATION")
internal object SpeedVolumeItemViewFactory : (ViewGroup) -> Unit, KoinComponent {

    private val mAppHandler: Handler by inject()
    private val mSpeedVolumeManager: ISpeedVolumeManager by inject()
    private val mLogger: org.slf4j.Logger = org.slf4j.LoggerFactory.getLogger(this.javaClass.simpleName)

    private val mListMultipleSdvcViewId: Int = View.generateViewId()

    /**
     * @param view => com.xiaopeng.xui.widget.XScrollView
     */
    override fun invoke(view: ViewGroup) {
        if (view.findViewById<View>(mListMultipleSdvcViewId) != null) {
            mLogger.warn("SpeedVolumeItemViewFactory:invoke view={}", view)
            return
        }

        // context = com.xiaopeng.car.settings.ui.activity.MainActivity
        val context: Context = view.context as Activity
        val mSoldierLevel: View = view.findViewById(id = "soldier_level")
        val parentViewGroup: XLinearLayout = mSoldierLevel.parent.parent as XLinearLayout

        /**
         *  <com.xiaopeng.xui.widget.XListMultiple
         *      android:id="@+id/soldier_level"
         *      style="@style/XList.Multiple"
         *      android:layout_marginTop="@dimen/padding_normal"
         *      android:background="@drawable/list_item_top_arc_bg"
         *      android:visibility="gone"
         *      app:list_multiple_bottom="@layout/laboratory_list_multiple_action_segmented_level"
         *      app:list_multiple_text="@string/laboratory_soldier_level"
         *      app:list_multiple_text_sub="@string/laboratory_soldier_tips" />
         */
        val styleXListMultiple = context.findHostStyle("XList.Multiple")
        val xListMultipleSdvcItem = XListMultiple(context, null, 0, styleXListMultiple)

        val bottomStub: ViewStub = xListMultipleSdvcItem.findViewById(id = "x_list_bottom")
        bottomStub.layoutResource = context.findHostLayout("laboratory_list_multiple_action_segmented_level")
        val bottom = bottomStub.inflate()
        val xTabLayout: XTabLayout = bottom.findViewById(id = "soldier_level_segment")
        xTabLayout.id = View.generateViewId()
        xTabLayout.setVuiLabel("随速音量")
        xTabLayout.setOnTabChangeListener(mOnTabChangeListener)
        xListMultipleSdvcItem.id = mListMultipleSdvcViewId
        val sourceParams = mSoldierLevel.layoutParams
        xListMultipleSdvcItem.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, sourceParams.height).apply {
            topMargin = (sourceParams as? ViewGroup.MarginLayoutParams)?.topMargin ?: 0
            bottomMargin = context.findHostDimen("padding_normal", topMargin)
        }
        xListMultipleSdvcItem.setText("随速音量")
        xListMultipleSdvcItem.setTextSub("音量随车速自动变大变小，车速快就大声，车速慢就小声")
        xListMultipleSdvcItem.visibility = View.VISIBLE
        xListMultipleSdvcItem.cloneVuiByView(mSoldierLevel)
        xListMultipleSdvcItem.setThemedBackground(context.findHostDrawable("x_list_item_selector_new"))
        parentViewGroup.addView(xListMultipleSdvcItem, 4)

        mAppHandler.postDelayed(RefreshRunnable(xTabLayout), 200)
    }

    private fun XListMultiple.setThemedBackground(backgroundId: Int) {
        setBackgroundResource(backgroundId)
        Reflect.on(this)
            .field("mXViewDelegate")
            .call("getThemeViewModel")
            .call("setBackgroundResource", backgroundId)
    }

    private class RefreshRunnable(private val mTabLayout: XTabLayout) : Runnable {
        override fun run() {
            val level: Int = mSpeedVolumeManager.getLevel()
            mTabLayout.selectTab(level)
            mLogger.info("SpeedVolumeItemViewFactory:init level tab restored, level={}", level)
        }
    }

    private val mOnTabChangeListener: XTabLayout.OnTabChangeListener = object : XTabLayout.OnTabChangeListener {
        override fun onInterceptTabChange(tabLayout: XTabLayout, index: Int, animated: Boolean, fromUser: Boolean): Boolean = false

        override fun onTabChangeStart(tabLayout: XTabLayout, index: Int, animated: Boolean, fromUser: Boolean) = Unit

        override fun onTabChangeEnd(tabLayout: XTabLayout, index: Int, animated: Boolean, fromUser: Boolean) {
            mLogger.debug("SpeedVolumeItemViewFactory:onTabChangeEnd: index={}, animated={}, fromUser={}", index, animated, fromUser)
            if (fromUser.not()) {
                return
            }
            mSpeedVolumeManager.setLevel(index)
        }
    }

    @SuppressLint("DiscouragedApi")
    private fun <T : View> View.findViewById(id: String): T {
        return findViewById(resources.getIdentifier(id, "id", context.packageName))
    }

    @SuppressLint("DiscouragedApi")
    private fun Context.getColorStateList(id: String): ColorStateList {
        return ContextCompat.getColorStateList(this, resources.getIdentifier(id, "color", this.packageName))!!
    }

    private fun Int.toDp(context: Context): Int {
        return (this * context.resources.displayMetrics.density + 0.5f).toInt()
    }

    @SuppressLint("DiscouragedApi")
    private fun Context.getString(id: String): String {
        return resources.getString(resources.getIdentifier(id, "string", packageName))
    }

    private fun View.cloneVuiByView(view: View) {
        val targetAttributeSet: HashMap<String, Int> = Reflect.on(view)
            .field("mXViewDelegate")
            .call("getThemeViewModel")
            .field("mAttributeSet")
            .get()

        val selfAttributeSet: HashMap<String, Int> = Reflect.on(this)
            .field("mXViewDelegate")
            .call("getThemeViewModel")
            .field("mAttributeSet")
            .get()

        selfAttributeSet.putAll(targetAttributeSet)
    }

}
