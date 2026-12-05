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

package com.xiaopeng.build.commons.extensions

import java.io.File

/**
 * 把当前目录的内容复制到 [target]，[target] 已存在时先删除，避免残留上一轮的 class。
 */
internal fun File.copyDirectoryTo(target: File) {
    target.deleteRecursively()
    copyRecursively(target = target, overwrite = true)
}

/**
 * 把多个路径拼成 Allatori classpath 需要的文本，分隔符与当前操作系统一致。
 */
internal fun Iterable<File>.toAllatoriClasspathText(): String {
    return joinToString(separator = File.pathSeparator) { file -> file.absolutePath }
}

/**
 * 把路径转成可以安全写入 XML 属性值的文本。
 */
internal fun String.toAllatoriXmlText(): String {
    return replace(oldValue = "&", newValue = "&amp;")
        .replace(oldValue = "<", newValue = "&lt;")
        .replace(oldValue = ">", newValue = "&gt;")
        .replace(oldValue = "\"", newValue = "&quot;")
}
