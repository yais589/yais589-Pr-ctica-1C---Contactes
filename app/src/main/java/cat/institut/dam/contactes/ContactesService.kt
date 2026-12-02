package cat.institut.dam.contactes

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

/**
 * ContactesService — l'accés a les dades: la xarxa, la còpia local i les
 * imatges.
 *
 * Cap mètode d'aquest objecte es pot cridar des del fil principal si fa una
 * petició HTTP: la crida lenta ha d'anar en un fil de segon pla.
 */
object ContactesService {

    /** L'API pública de prova amb 10 usuaris ficticis. */
    const val URL_CONTACTES = "https://jsonplaceholder.typicode.com/users"

    /**
     * Fa la petició HTTP i torna la llista de contactes. Llança una excepció
     * si no hi ha xarxa, si el servidor no respon o si la resposta no és JSON.
     */
    fun desDeXarxa(): List<Contacte> {
        val connexio = URL(URL_CONTACTES).openConnection() as HttpURLConnection
        try {
            connexio.requestMethod = "GET"
            connexio.connectTimeout = 8000
            connexio.readTimeout = 8000

            if (connexio.responseCode != HttpURLConnection.HTTP_OK) {
                throw IllegalStateException("El servidor ha respost amb ${connexio.responseCode}")
            }

            val text = connexio.inputStream.bufferedReader().use { it.readText() }
            return parseja(text)
        } finally {
            connexio.disconnect()
        }
    }

    /** Llegeix la còpia local de `assets/contactes.json`. */
    fun desDeRecurs(context: Context): List<Contacte> {
        val text = context.assets.open("contactes.json").bufferedReader().use { it.readText() }
        return parseja(text)
    }

    /** Converteix el text JSON (un array d'objectes) en una llista de contactes. */
    fun parseja(text: String): List<Contacte> {
        val array = JSONArray(text)
        val contactes = mutableListOf<Contacte>()
        for (i in 0 until array.length()) {
            contactes.add(Contacte.desDeJson(array.getJSONObject(i)))
        }
        return contactes
    }

    /** Baixa una imatge i la torna com a Bitmap, o null si no ho aconsegueix. */
    fun baixaImatge(url: String): Bitmap? {
        val connexio = URL(url).openConnection() as HttpURLConnection
        return try {
            connexio.connectTimeout = 8000
            connexio.readTimeout = 8000
            connexio.inputStream.use { entrada -> BitmapFactory.decodeStream(entrada) }
        } catch (e: Exception) {
            null
        } finally {
            connexio.disconnect()
        }
    }
}
