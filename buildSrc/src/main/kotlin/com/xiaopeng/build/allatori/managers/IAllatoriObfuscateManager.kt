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

import java.io.File

/**
 * 负责调用 Allatori 混淆器本体。
 */
interface IAllatoriObfuscateManager {

    /**
     * 使用展开后的配置执行一次混淆。
     *
     * @param variantName 变体名，例如 `release`。
     * @param configFile  展开后的 Allatori 配置文件。
     */
    fun obfuscate(variantName: String, configFile: File)

}
