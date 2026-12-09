package es.sofia.robot.app

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import es.sofia.robot.Identidad
import kotlinx.serialization.json.Json
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Lo poco que recuerda la app. La clave del PC se cifra con otra que no puede salir del móvil. */
class Guardado(contexto: Context) {
    private val datos = contexto.getSharedPreferences("robot", Context.MODE_PRIVATE)

    var identidad: Identidad?
        get() = try {
            datos.getString("identidad", null)?.let { Json.decodeFromString<Identidad>(descifrar(it)) }
        } catch (_: Exception) {                              // clave perdida o archivo dañado: se empareja de nuevo
            null
        }
        set(v) = datos.edit(commit = true) { if (v == null) remove("identidad") else putString("identidad", cifrar(Json.encodeToString(v))) }

    var microfono: Boolean
        get() = datos.getBoolean("microfono", true)
        set(v) = datos.edit { putBoolean("microfono", v) }

    var camara: Boolean
        get() = datos.getBoolean("camara", true)
        set(v) = datos.edit { putBoolean("camara", v) }

    /** De 0 a 1; negativo, el que tenga puesto el móvil. */
    var brillo: Float
        get() = datos.getFloat("brillo", -1f)
        set(v) = datos.edit { putFloat("brillo", v) }

    fun nuevoArranque(): Int = (datos.getInt("arranques", 0) + 1).also { datos.edit { putInt("arranques", it) } }

    private fun clave(): SecretKey {
        val almacen = KeyStore.getInstance(ALMACEN).apply { load(null) }
        (almacen.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ALMACEN).run {
            init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
            generateKey()
        }
    }

    private fun cifrar(t: String): String {
        val c = Cipher.getInstance(MODO).apply { init(Cipher.ENCRYPT_MODE, clave()) }
        return Base64.encodeToString(c.iv + c.doFinal(t.encodeToByteArray()), Base64.NO_WRAP)
    }

    private fun descifrar(t: String): String {
        val b = Base64.decode(t, Base64.NO_WRAP)
        val c = Cipher.getInstance(MODO).apply { init(Cipher.DECRYPT_MODE, clave(), GCMParameterSpec(128, b, 0, IV)) }
        return c.doFinal(b, IV, b.size - IV).decodeToString()
    }

    private companion object {
        const val ALMACEN = "AndroidKeyStore"
        const val ALIAS = "identidad"
        const val MODO = "AES/GCM/NoPadding"
        const val IV = 12
    }
}
