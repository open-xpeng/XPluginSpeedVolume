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

package com.xiaopeng.build.allatori.managers

import org.gradle.api.Task
import java.io.File

/**
 * 提供 Allatori 混淆期需要的 classpath。
 */
interface IAllatoriClasspathManager {

    /**
     * 获取该变体的启动类路径，通常是 Android SDK 的 `android.jar`。
     *
     * @param variantName 变体名，例如 `release`。
     * @param compileTask 该变体的 Kotlin 编译任务。
     */
    fun getBootClasspath(variantName: String, compileTask: Task): List<File>

    /**
     * 获取该变体的编译期依赖，AAR 会被转成 classes jar。
     *
     * @param variantName 变体名，例如 `release`。
     */
    fun getCompileClasspath(variantName: String): List<File>

}
