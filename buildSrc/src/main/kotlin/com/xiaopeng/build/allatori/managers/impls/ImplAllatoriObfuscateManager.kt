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

package com.xiaopeng.build.allatori.managers.impls

import com.allatori.Obfuscate
import com.xiaopeng.build.allatori.managers.IAllatoriObfuscateManager
import org.gradle.api.GradleException
import java.io.File

/**
 * 直接在构建 JVM 内调用 Allatori。
 *
 * 混淆器作为 `buildSrc/libs` 的依赖引入，因此不需要再起子进程：
 * 直接调用 [Obfuscate.main]，它的输出由 Gradle 捕获后进入构建日志。
 *
 * 注意：Allatori 在环境或配置异常时可能调用 `System.exit`，会连带结束当前 Gradle daemon。
 * 这里刻意不做拦截，便于第一时间暴露环境问题。
 */
class ImplAllatoriObfuscateManager : IAllatoriObfuscateManager {

    override fun obfuscate(variantName: String, configFile: File) {
        try {
            Obfuscate.main(arrayOf(configFile.absolutePath))
        } catch (throwable: Throwable) {
            throw GradleException("Allatori[$variantName] 混淆失败：${throwable.message}", throwable)
        }
    }

}
