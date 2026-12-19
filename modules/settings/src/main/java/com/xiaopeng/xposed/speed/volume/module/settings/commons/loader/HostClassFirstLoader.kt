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

package com.xiaopeng.xposed.speed.volume.module.settings.commons.loader


import org.joor.Reflect
import java.net.URL
import kotlin.jvm.java

class HostClassFirstLoader(
    private val mHostClassLoader: ClassLoader,
    private val mParentClassLoader: ClassLoader
) : ClassLoader() {

    companion object {
        fun injectClassLoader(hostClassLoader: ClassLoader) {
            val selfClassLoader: ClassLoader = requireNotNull(HostClassFirstLoader::class.java.classLoader)
            val selfParentClassLoader: ClassLoader = Reflect.on(selfClassLoader).get("parent")

            if (selfParentClassLoader.javaClass != HostClassFirstLoader::class.java) {
                Reflect.on(selfClassLoader).set("parent", HostClassFirstLoader(hostClassLoader, selfParentClassLoader))
            }
        }
    }

    private val mNeedLoadFromHostClassLoaderPackageList: List<String> = listOf(
        "android.",
        "androidx.",
        "com.xiaopeng.xui."
    )

    private fun switchHostClass(name: String): Boolean {
        return mNeedLoadFromHostClassLoaderPackageList.any { name.startsWith(prefix = it) }
    }

    @Throws(ClassNotFoundException::class)
    override fun loadClass(name: String, resolve: Boolean): Class<*> {
        return if (switchHostClass(name)) {
            mHostClassLoader.loadClass(name)
        } else {
            mParentClassLoader.loadClass(name)
        }
    }

    override fun getResource(name: String): URL? {
        return mParentClassLoader.getResource(name) ?: mHostClassLoader.getResource(name)
    }

}
