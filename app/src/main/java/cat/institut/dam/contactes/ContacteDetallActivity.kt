package cat.institut.dam.contactes

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.AlarmClock
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

/**
 * ContacteDetallActivity — la fitxa d'un contacte.
 *
 * Rep l'id del contacte per l'Intent i en busca les dades al repositori
 * compartit. Mostra la foto, les dades i el favorit, i obre les aplicacions
 * del sistema amb Intents implícits.
 */
class ContacteDetallActivity : AppCompatActivity() {

    companion object {
        /** Clau de l'extra amb l'id del contacte. */
        const val EXTRA_ID = "extra_id"
        private const val REQUEST_FOTO = 200
    }

    private val filPrincipal = Handler(Looper.getMainLooper())

    private lateinit var contacte: Contacte
    private lateinit var ivFoto: ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detall)
        Finestres.aplica(this, findViewById<View>(R.id.arrel))

        val id = intent.getIntExtra(EXTRA_ID, -1)
        val trobat = ContactesRepository.contacte(id)
        if (trobat == null) {
            Toast.makeText(this, R.string.error_contacte, Toast.LENGTH_LONG).show()
            finish()
            return
        }
        contacte = trobat

        ivFoto = findViewById(R.id.ivFoto)
        findViewById<TextView>(R.id.tvNom).text = contacte.nom
        findViewById<TextView>(R.id.tvEmail).text = contacte.email
        findViewById<TextView>(R.id.tvTelefon).text = contacte.telefon
        findViewById<TextView>(R.id.tvAdreca).text = contacte.adrecaCompleta
        findViewById<TextView>(R.id.tvWeb).text = contacte.web

        preparaFavorit()
        mostraFoto()
        preparaBotons()
    }

    /** La casella reflecteix el repositori i el modifica quan l'usuari la toca. */
    private fun preparaFavorit() {
        val chkFavorit = findViewById<CheckBox>(R.id.chkFavorit)
        chkFavorit.setOnCheckedChangeListener(null)
        chkFavorit.isChecked = ContactesRepository.esFavorit(contacte.id)
        chkFavorit.setOnCheckedChangeListener { _, marcada ->
            if (marcada != ContactesRepository.esFavorit(contacte.id)) {
                ContactesRepository.alternaFavorit(contacte.id)
            }
        }
    }

    /**
     * Mostra la foto triada per l'usuari o, si no n'hi ha, la descarrega de la
     * xarxa en un fil de segon pla. Mentre no arriba (o si falla) es veu el
     * dibuix per defecte.
     */
    private fun mostraFoto() {
        val propia = ContactesRepository.foto(contacte.id)
        if (propia != null) {
            ivFoto.setImageURI(propia)
            return
        }

        ivFoto.setImageResource(R.drawable.ic_contacte)
        Thread {
            val bitmap = ContactesService.baixaImatge(contacte.urlAvatar)
            if (bitmap != null) {
                filPrincipal.post { ivFoto.setImageBitmap(bitmap) }
            }
        }.start()
    }

    /** Assigna a cada botó l'Intent implícit que obre una altra aplicació. */
    private fun preparaBotons() {
        findViewById<Button>(R.id.btnTrucar).setOnClickListener {
            obre(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contacte.telefon}")))
        }

        findViewById<Button>(R.id.btnCorreu).setOnClickListener {
            obre(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${contacte.email}")))
        }

        findViewById<Button>(R.id.btnMapa).setOnClickListener {
            val etiqueta = Uri.encode(contacte.nom)
            val posicio = "${contacte.latitud},${contacte.longitud}"
            obre(Intent(Intent.ACTION_VIEW, Uri.parse("geo:$posicio?q=$posicio($etiqueta)")))
        }

        findViewById<Button>(R.id.btnWeb).setOnClickListener {
            obre(Intent(Intent.ACTION_VIEW, Uri.parse(contacte.web)))
        }

        findViewById<Button>(R.id.btnAlarma).setOnClickListener {
            val alarma = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, 9)
                putExtra(AlarmClock.EXTRA_MINUTES, 0)
                putExtra(
                    AlarmClock.EXTRA_MESSAGE,
                    getString(R.string.alarma_missatge, contacte.nom)
                )
            }
            obre(alarma)
        }

        findViewById<Button>(R.id.btnGaleria).setOnClickListener { obreGaleria() }
    }

    /**
     * Obre un Intent implícit. Si cap aplicació del sistema el pot atendre,
     * l'Android llança ActivityNotFoundException i aquí s'avisa l'usuari en
     * comptes de deixar caure l'aplicació.
     */
    private fun obre(intent: Intent) {
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.error_app_no_disponible, Toast.LENGTH_LONG).show()
        }
    }

    /** Obre el selector de fotos del sistema. */
    private fun obreGaleria() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
            )
        }
        @Suppress("DEPRECATION")
        startActivityForResult(intent, REQUEST_FOTO)
    }

    /** Rep la foto triada: en desa la URI i la mostra a la fitxa. */
    @Deprecated("El projecte base fa servir startActivityForResult")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_FOTO || resultCode != RESULT_OK) return

        val uri = data?.data ?: return
        try {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (e: SecurityException) {
            // Alguns selectors no concedeixen un permís persistent.
        }
        ContactesRepository.desaFoto(contacte.id, uri)
        ivFoto.setImageURI(uri)
    }
}
