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

package com.xiaopeng.xui.widget;

import android.content.Context;
import android.util.AttributeSet;

import androidx.annotation.Nullable;

public class XTabLayout extends XLinearLayout {
    public XTabLayout(Context context) {
        super(context);
    }

    public XTabLayout(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public XTabLayout(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public XTabLayout(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
    }

    public void setVuiLabel(String label) {
        throw new RuntimeException("Stub!");
    }

    public int getTabCount() {
        throw new RuntimeException("Stub!");
    }

    public void setOnTabChangeListener(OnTabChangeListener listener) {
        throw new RuntimeException("Stub!");
    }

    public void selectTab(int index) {
        throw new RuntimeException("Stub!");
    }

    public interface OnTabChangeListener {
        boolean onInterceptTabChange(XTabLayout tabLayout, int index, boolean animated, boolean fromUser);

        void onTabChangeStart(XTabLayout tabLayout, int index, boolean animated, boolean fromUser);

        void onTabChangeEnd(XTabLayout tabLayout, int index, boolean animated, boolean fromUser);
    }

}
