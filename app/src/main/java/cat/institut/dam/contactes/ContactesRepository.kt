package cat.institut.dam.contactes

import android.net.Uri

/**
 * ContactesRepository — les dades compartides entre les dues pantalles.
 *
 * És un `object`: existeix una sola vegada per a tota l'aplicació. La llista
 * la carrega MainActivity i la fitxa la consulta pel seu id, de manera que les
 * dues pantalles veuen sempre les mateixes dades (i els mateixos favorits).
 */
object ContactesRepository {

    private val contactes = mutableListOf<Contacte>()
    private val favorits = mutableSetOf<Int>()
    private val fotos = mutableMapOf<Int, Uri>()

    /** La llista de contactes carregats. */
    val llista: List<Contacte>
        get() = contactes

    /** Substitueix la llista de contactes. */
    fun actualitza(novs: List<Contacte>) {
        contactes.clear()
        contactes.addAll(novs)
    }

    /** Busca un contacte pel seu identificador. */
    fun contacte(id: Int): Contacte? = contactes.firstOrNull { it.id == id }

    fun esFavorit(id: Int): Boolean = favorits.contains(id)

    /** Marca el contacte com a favorit si no ho era i el desmarca si ho era. */
    fun alternaFavorit(id: Int) {
        if (!favorits.remove(id)) {
            favorits.add(id)
        }
    }

    /**
     * Filtra la llista pel nom, la ciutat o el correu. Amb el text buit torna
     * tots els contactes: si no ho fes, el cercador quedaria buit en esborrar
     * l'última lletra.
     */
    fun cerca(texte: String): List<Contacte> {
        val t = texte.trim()
        if (t.isEmpty()) return contactes.toList()
        return contactes.filter { contacte ->
            contacte.nom.contains(t, ignoreCase = true) ||
                contacte.ciutat.contains(t, ignoreCase = true) ||
                contacte.email.contains(t, ignoreCase = true)
        }
    }

    /** Desa la foto que l'usuari ha triat a la galeria. */
    fun desaFoto(id: Int, uri: Uri) {
        fotos[id] = uri
    }

    /** La foto triada per a un contacte, si n'hi ha. */
    fun foto(id: Int): Uri? = fotos[id]
}
