package cat.institut.dam.contactes

import org.json.JSONObject

/**
 * Contacte — el model de dades d'un contacte.
 *
 * És una `data class` perquè el compilador hi genera el constructor, l'equals
 * i el copy(). Els tres valors calculats (inicials, adreça i avatar) no són
 * dades del servidor: es dedueixen de les altres propietats.
 */
data class Contacte(
    val id: Int,
    val nom: String,
    val username: String,
    val email: String,
    val telefon: String,
    val web: String,
    val carrer: String,
    val ciutat: String,
    val codiPostal: String,
    val latitud: Double,
    val longitud: Double
) {

    /** Les inicials de fins a dues paraules del nom, per al cercle de la fila. */
    val inicials: String
        get() = nom.trim()
            .split(" ")
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercase() }

    /** Carrer, ciutat i codi postal en una sola línia. */
    val adrecaCompleta: String
        get() = listOf(carrer, "$codiPostal $ciutat".trim())
            .filter { it.isNotBlank() }
            .joinToString(", ")

    /** Adreça de la imatge del contacte. */
    val urlAvatar: String
        get() = "https://i.pravatar.cc/300?u=$username"

    companion object {

        /**
         * Converteix un objecte JSON del servidor (o de la còpia local) en un
         * Contacte. El JSON té l'adreça niuada dins de "address" i, dins seu,
         * les coordenades a "geo".
         */
        fun desDeJson(json: JSONObject): Contacte {
            val adreca = json.getJSONObject("address")
            val geo = adreca.getJSONObject("geo")
            return Contacte(
                id = json.getInt("id"),
                nom = json.getString("name"),
                username = json.optString("username"),
                email = json.optString("email"),
                telefon = json.optString("phone"),
                web = adrecaWeb(json.optString("website")),
                carrer = adreca.optString("street"),
                ciutat = adreca.optString("city"),
                codiPostal = adreca.optString("zipcode"),
                latitud = geo.optString("lat").toDoubleOrNull() ?: 0.0,
                longitud = geo.optString("lng").toDoubleOrNull() ?: 0.0
            )
        }

        /** El servidor torna l'adreça web sense esquema: l'afegim aquí. */
        private fun adrecaWeb(web: String): String =
            if (web.startsWith("http")) web else "https://$web"
    }
}
