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
 * 负责把混淆配置模板展开成 Allatori 可直接读取的配置文件。
 */
interface IAllatoriConfigManager {

    /**
     * 展开配置模板中的占位符，并在模块 build 目录下生成完整配置。
     *
     * @param variantName 变体名，例如 `release`。
     * @param classesRoot 该变体的 Kotlin 编译输出目录。
     * @param compileTask 该变体的 Kotlin 编译任务，用于取 classpath。
     */
    fun prepareConfigFile(variantName: String, classesRoot: File, compileTask: Task): File

}
