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

package com.xiaopeng.build.allatori.modules

import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.io.encoding.Base64

/**
 * Allatori 自定义字符串加密的构建期入口。
 *
 * 在 `allatori.xml` 中通过 `string-encryption-type=custom(...)` 指向本类的 [encrypt]：
 * 混淆期 Allatori 对每个字面量调用它，把明文替换成密文，并在原位置插入运行期的解密调用。
 *
 * 与运行期的 `com.xiaopeng.xposed.speed.volume.commons.crypt.AllatoriStringCrypto.decrypt` 严格对称：
 * 算法、密钥、IV、字符集、Base64 变体任一不一致，都会让全部字面量变成乱码或解密抛异常。
 * 修改此处时必须同步修改运行期实现。
 *
 * 本类只在构建期使用，不会进入 APK 产物。
 */
object AllatoriStringEncryptionModule {

    private val mHashKeyValue: Long by lazy {
        "com.xiaopeng.xposed.speed.volume".hashCode().toUInt().toLong()
    }

    /**
     * Allatori 加密入口，把明文字符串转成 Base64 密文。
     *
     * @param value 原始字面量。
     * @return 可安全写入 class 常量池的 Base64 密文。
     */
    @JvmStatic
    @Synchronized
    fun encrypt(value: String): String {
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        val secretKeySpec = SecretKeySpec("${mHashKeyValue}e9632b12a820f0784eb353".toByteArray(charset = Charsets.UTF_8), "AES")
        val ivParameterSpec = IvParameterSpec("3e9632b12a820f07".toByteArray(charset = Charsets.UTF_8))
        cipher.init(Cipher.ENCRYPT_MODE, secretKeySpec, ivParameterSpec)

        val encrypted: ByteArray = cipher.doFinal(value.toByteArray(charset = Charsets.UTF_8))
        return Base64.encode(source = encrypted)
    }

}
