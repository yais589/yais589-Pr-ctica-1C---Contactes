package cat.institut.dam.contactes

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

/**
 * MainActivity — la llista de contactes.
 *
 * Carrega les dades del servidor (o de la còpia local si no hi ha xarxa),
 * les mostra a la llista, les filtra pel cercador i obre la fitxa del
 * contacte que l'usuari premi.
 */
class MainActivity : AppCompatActivity() {

    companion object {
        /** Codi de la petició de permís de notificacions. */
        private const val REQUEST_NOTIFICACIONS = 100
    }

    private val filPrincipal = Handler(Looper.getMainLooper())

    private lateinit var etCerca: EditText
    private lateinit var btnActualitza: Button
    private lateinit var pbCarga: ProgressBar
    private lateinit var txtBuit: TextView
    private lateinit var txtAvis: TextView
    private lateinit var rvContactes: RecyclerView
    private lateinit var adapter: ContacteAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        Finestres.aplica(this, findViewById<View>(R.id.arrel))

        etCerca = findViewById(R.id.etCerca)
        btnActualitza = findViewById(R.id.btnActualitza)
        pbCarga = findViewById(R.id.pbCarga)
        txtBuit = findViewById(R.id.txtBuit)
        txtAvis = findViewById(R.id.txtAvis)
        txtAvis.setText(R.string.avis_dades_locals)
        rvContactes = findViewById(R.id.rvContactes)

        // TODO 1: l'adapter i el gestor de disposició de la llista.
        adapter = ContacteAdapter(
            onContacteClick = { contacte -> obreDetall(contacte) },
            onFavoritClick = { contacte -> ContactesRepository.alternaFavorit(contacte.id) }
        )
        rvContactes.layoutManager = LinearLayoutManager(this)
        rvContactes.adapter = adapter

        // TODO 2: filtrar a cada tecla.
        etCerca.doAfterTextChanged { text ->
            adapter.actualitza(ContactesRepository.cerca(text?.toString().orEmpty()))
            actualitzaBuit()
        }

        // TODO 3: tornar a carregar els contactes.
        btnActualitza.setOnClickListener { carrega() }

        carrega()
    }

    override fun onResume() {
        super.onResume()
        // En tornar de la fitxa el favorit pot haver canviat: es repinta la llista.
        if (::adapter.isInitialized) {
            adapter.actualitza(ContactesRepository.cerca(etCerca.text.toString()))
            actualitzaBuit()
        }
    }

    /**
     * Carrega els contactes en un fil de segon pla.
     *
     * Primer prova la xarxa; si falla, llegeix la còpia local
     * `assets/contactes.json` i mostra l'avís. Quan acaba, torna al fil
     * principal per actualitzar la interfície i demanar el permís de
     * notificacions.
     */
    private fun carrega() {
        pbCarga.visibility = View.VISIBLE

        Thread {
            var desDeLaXarxa = true
            var contactes: List<Contacte> = try {
                ContactesService.desDeXarxa()
            } catch (e: Exception) {
                desDeLaXarxa = false
                try {
                    ContactesService.desDeRecurs(this@MainActivity)
                } catch (e: Exception) {
                    emptyList()
                }
            }

            filPrincipal.post {
                pbCarga.visibility = View.GONE

                ContactesRepository.actualitza(contactes)
                adapter.actualitza(ContactesRepository.cerca(etCerca.text.toString()))
                txtAvis.visibility = if (desDeLaXarxa) View.GONE else View.VISIBLE
                actualitzaBuit()

                if (contactes.isEmpty()) {
                    Toast.makeText(this, R.string.error_carrega, Toast.LENGTH_LONG).show()
                } else {
                    // TODO 4 i 5: primer es demana el permís; si ja el tenim,
                    // la notificació es mostra directament.
                    if (potNotificar()) {
                        Notificacions.mostra(this, contactes.size)
                    } else {
                        demanaPermisNotificacions()
                    }
                }
            }
        }.start()
    }

    /** Obre la fitxa del contacte amb un Intent explícit que porta l'id. */
    private fun obreDetall(contacte: Contacte) {
        val intent = Intent(this, ContacteDetallActivity::class.java)
        intent.putExtra(ContacteDetallActivity.EXTRA_ID, contacte.id)
        startActivity(intent)
    }

    /** Mostra el text d'estat buit que toqui segons si hi ha cerca o no. */
    private fun actualitzaBuit() {
        val buit = adapter.itemCount == 0
        txtBuit.visibility = if (buit) View.VISIBLE else View.GONE
        txtBuit.setText(
            if (etCerca.text.isNullOrBlank()) R.string.txt_buit else R.string.txt_buit_cerca
        )
    }

    /** Cert si la versió d'Android no demana permís o si l'usuari ja l'ha concedit. */
    private fun potNotificar(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

    /**
     * A partir d'Android 13 (API 33) cal demanar permís en temps d'execució
     * per poder mostrar notificacions. En versions anteriors el permís no
     * existeix i no cal demanar-lo.
     */
    private fun demanaPermisNotificacions() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val permissio = Manifest.permission.POST_NOTIFICATIONS
        if (ContextCompat.checkSelfPermission(this, permissio) == PackageManager.PERMISSION_GRANTED) {
            return
        }
        requestPermissions(arrayOf(permissio), REQUEST_NOTIFICACIONS)
    }

    /**
     * Resposta de l'usuari a la petició de permís: si el concedeix es mostra
     * la notificació; si el denega, s'avisa amb un Toast i la llista continua
     * funcionant igual.
     */
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_NOTIFICACIONS) {
            val concedit = grantResults.isNotEmpty() &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED
            if (concedit) {
                Notificacions.mostra(this, ContactesRepository.llista.size)
            } else {
                // TODO 6: avisa l'usuari que no es mostraran notificacions.
                Toast.makeText(this, R.string.permis_denegada, Toast.LENGTH_LONG).show()
            }
        }
    }
}
