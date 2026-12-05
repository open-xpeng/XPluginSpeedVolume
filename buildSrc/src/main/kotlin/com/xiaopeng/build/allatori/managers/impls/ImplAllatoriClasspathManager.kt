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

import com.xiaopeng.build.allatori.managers.IAllatoriClasspathManager
import com.xiaopeng.build.commons.extensions.toAllatoriCompileClasspathName
import com.xiaopeng.build.commons.extensions.toAllatoriJavaCompileTaskName
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.artifacts.Configuration
import org.gradle.api.attributes.Attribute
import org.gradle.api.file.FileCollection
import org.gradle.api.tasks.compile.JavaCompile
import java.io.File

/**
 * 基于 AGP 的编译任务与依赖配置实现 [IAllatoriClasspathManager]。
 *
 * 这里只使用 Gradle 自带的 [JavaCompile]、[Configuration] 等类型，不引用 AGP 的类型：
 * 一旦把 AGP 放进 buildSrc 的运行时 classpath，根工程的插件声明会报
 * `plugin is already on the classpath with an unknown version`。
 */
class ImplAllatoriClasspathManager(private val mProject: Project) : IAllatoriClasspathManager {

    override fun getBootClasspath(variantName: String, compileTask: Task): List<File> {
        val candidateFiles: LinkedHashSet<File> = LinkedHashSet()
        val javaCompileTask: JavaCompile? = mProject.tasks.findByName(toAllatoriJavaCompileTaskName(variantName = variantName)) as? JavaCompile
        if (javaCompileTask != null) {
            candidateFiles.addAll(javaCompileTask.options.bootstrapClasspath?.files.orEmpty())
            candidateFiles.addAll(javaCompileTask.classpath.files)
        }
        candidateFiles.addAll(compileTask.inputs.files.files)
        // AGP 在 Java 编译任务的 classpath 里放的是 android.jar，这里只挑它作为启动类路径；
        // 找不到就直接失败，否则 Allatori 会在没有 SDK 类型的情况下静默地少做一部分混淆
        val androidJar: File = candidateFiles
                                   .filter { it.isFile }
                                   .firstOrNull { it.name == "android.jar" }
                               ?: throw GradleException("找不到 android.jar，无法为 Allatori 提供 Android SDK 启动类路径")
        return listOf(androidJar)
    }

    override fun getCompileClasspath(variantName: String): List<File> {
        val compileConfiguration: Configuration = mProject.configurations.getByName(toAllatoriCompileClasspathName(variantName = variantName))
        // 指定 artifactType=jar 后，AGP 会把 AAR 转成 classes jar，Allatori 才能直接读取
        val compileArtifacts: FileCollection = compileConfiguration.incoming.artifactView {
            attributes {
                attribute(Attribute.of("artifactType", String::class.java), "jar")
            }
        }.files
        return compileArtifacts.files.filter { file: File -> file.isFile }
    }

}
