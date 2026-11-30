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

package com.xiaopeng.xposed.speed.volume.commons.crypt

import android.util.Base64
import android.util.LruCache
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

@Suppress("unused")
object AllatoriStringCrypto : KoinComponent {

    private val mLruCache: LruCache<String, String> = LruCache(512)
    private val mHashKeyValue: Long by inject()

    private val mCipher: Cipher by lazy {
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        val secretKeySpec = SecretKeySpec("${mHashKeyValue}e9632b12a820f0784eb353".toByteArray(charset = Charsets.UTF_8), "AES")
        val ivParameterSpec = IvParameterSpec("3e9632b12a820f07".toByteArray(charset = Charsets.UTF_8))
        cipher.init(Cipher.DECRYPT_MODE, secretKeySpec, ivParameterSpec)
        return@lazy cipher
    }


    /**
     * 解密函数
     * <p>
     * 加密函数由Allatori提供，具体详情请看
     *
     * @param value 被加密后的字符串
     * @url <a href="http://www.allatori.com/doc.html#property-string-encryption">AllAtori官网</a>
     * @return 解密后的字符串
     */
    @JvmStatic
    fun decrypt(value: String): String {
        val cached: String? = mLruCache.get(value)
        if (cached != null) {
            return cached
        }

        val byteStr = Base64.decode(value.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        val decrypted = mCipher.doFinal(byteStr).toString(charset = Charsets.UTF_8)
        mLruCache.put(value, decrypted);
        return decrypted
    }

}
