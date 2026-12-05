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

package com.xiaopeng.build.allatori

import org.gradle.api.GradleException
import org.gradle.api.Project
import java.io.File

/**
 * Allatori 混淆配置，对应模块脚本中的 `allatori { }` 块。
 */
open class AllatoriExtension {

    /**
     * 是否启用 Allatori 混淆，默认启用。
     *
     * 关闭后插件不再展开配置、不再调用 Allatori，编译输出保持未混淆状态；
     * 若该模块上一次构建残留了混淆后的输出，编译任务开始前仍会用未混淆快照还原。
     */
    var enabled: Boolean = true

    /**
     * 混淆配置模板路径，默认当前模块目录下的 `allatori.xml`。
     */
    private var mConfiguration: String = "allatori.xml"

    /**
     * 自定义命名字典路径，未指定时使用 `allatori.xml` 里配置的命名方案。
     */
    private var mNaming: String? = null

    /**
     * 指定混淆配置模板。
     *
     * 相对路径先按当前模块目录解析，找不到时再按仓库根目录解析，
     * 因此配置放在模块目录（例如 `app/allatori.xml`）或仓库根目录都可以。
     *
     * @param path 配置路径，相对当前模块目录或仓库根目录。
     */
    fun config(path: String) {
        mConfiguration = path
    }

    /**
     * 指定自定义命名字典，对应 Allatori 的 `custom(文件)` 命名方案。
     *
     * 字典每行是一个名称元素，类名、方法名、字段名由这些元素组合生成。
     *
     * @param path 字典路径，相对当前模块目录或仓库根目录。
     */
    fun naming(path: String) {
        mNaming = path
    }

    /**
     * 解析出实际存在的混淆配置文件。
     *
     * @param project 应用插件的模块。
     */
    internal fun resolveConfiguration(project: Project): File {
        return resolveFile(project = project, path = mConfiguration, description = "Allatori 混淆配置")
    }

    /**
     * 解析出实际存在的命名字典文件，未配置时返回 `null`。
     *
     * @param project 应用插件的模块。
     */
    internal fun resolveNaming(project: Project): File? {
        val path: String = mNaming ?: return null
        return resolveFile(project = project, path = path, description = "Allatori 命名字典")
    }

    /**
     * 按模块目录、仓库根目录的顺序解析出存在的文件。
     */
    private fun resolveFile(project: Project, path: String, description: String): File {
        val moduleFile: File = project.projectDir.resolve(path)
        if (moduleFile.isFile) {
            return moduleFile
        }
        val rootFile: File = project.rootProject.projectDir.resolve(path)
        if (rootFile.isFile) {
            return rootFile
        }
        throw GradleException("找不到$description：$path（已尝试 ${moduleFile.path} 与 ${rootFile.path}）")
    }

}
