package com.aivishu.app.voice
import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec

class KeyStoreSettings(context:Context){
 private val prefs=context.getSharedPreferences("ai_settings",Context.MODE_PRIVATE)
 private fun key():SecretKey {
 val ks=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
 return (ks.getKey("vishu_gemini",null) as? SecretKey) ?: KeyGenerator.getInstance("AES","AndroidKeyStore").apply{
 init(KeyGenParameterSpec.Builder("vishu_gemini",KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
 }.generateKey()
 }
 fun save(value:String){
 if(value.isBlank()){prefs.edit().remove("secret").remove("iv").apply();return}
 val c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key())
 prefs.edit().putString("secret",Base64.encodeToString(c.doFinal(value.toByteArray(Charsets.UTF_8)),Base64.NO_WRAP)).putString("iv",Base64.encodeToString(c.iv,Base64.NO_WRAP)).apply()
 }
 fun read():String=runCatching{
 val secret=prefs.getString("secret",null) ?: return ""
 val c=Cipher.getInstance("AES/GCM/NoPadding")
 c.init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,Base64.decode(prefs.getString("iv",""),Base64.NO_WRAP)))
 String(c.doFinal(Base64.decode(secret,Base64.NO_WRAP)),Charsets.UTF_8)
 }.getOrDefault("")
 var model:String
 get()=prefs.getString("model","gemini-2.5-flash") ?: "gemini-2.5-flash"
 set(value){prefs.edit().putString("model",value).apply()}
}
