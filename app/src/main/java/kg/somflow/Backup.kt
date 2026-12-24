package kg.somflow

import java.security.SecureRandom
import javax.crypto.*
import javax.crypto.spec.*

object Backup {
    private val magic="SOMFLOW1".toByteArray()
    private fun cipher(mode:Int,password:CharArray,salt:ByteArray,iv:ByteArray):Cipher{
        val spec=PBEKeySpec(password,salt,600000,256)
        val raw=try{SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded}
                finally{spec.clearPassword()}
        val key=SecretKeySpec(raw,"AES")
        raw.fill(0)
        return Cipher.getInstance("AES/GCM/NoPadding").apply{
            init(mode,key,GCMParameterSpec(128,iv))
            updateAAD(magic)
        }
    }
    fun pack(data:ByteArray,password:CharArray):ByteArray{
        val rng=SecureRandom()
        val salt=ByteArray(16).also(rng::nextBytes)
        val iv=ByteArray(12).also(rng::nextBytes)
        return magic+salt+iv+cipher(Cipher.ENCRYPT_MODE,password,salt,iv).doFinal(data)
    }
    fun unpack(data:ByteArray,password:CharArray):ByteArray{
        require(data.size>=52&&data.copyOfRange(0,8).contentEquals(magic)){"Это не файл копии SomFlow"}
        return cipher(Cipher.DECRYPT_MODE,password,data.copyOfRange(8,24),data.copyOfRange(24,36))
            .doFinal(data,36,data.size-36)
    }
}
