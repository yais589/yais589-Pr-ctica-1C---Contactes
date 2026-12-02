package cat.institut.dam.contactes

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

/**
 * ContacteAdapter — connecta la llista de contactes amb el RecyclerView.
 *
 * L'adapter no decideix res: quan l'usuari prem una fila o marca el favorit
 * crida un dels dos callbacks i és MainActivity qui fa la feina.
 */
class ContacteAdapter(
    private val onContacteClick: (Contacte) -> Unit,
    private val onFavoritClick: (Contacte) -> Unit
) : RecyclerView.Adapter<ContacteAdapter.ContacteViewHolder>() {

    private var contactes: List<Contacte> = emptyList()

    /** Substitueix les dades i repinta la llista sencera. */
    fun actualitza(novs: List<Contacte>) {
        contactes = novs
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ContacteViewHolder {
        val vista = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_contacte, parent, false)
        return ContacteViewHolder(vista)
    }

    override fun onBindViewHolder(holder: ContacteViewHolder, position: Int) {
        holder.bind(contactes[position])
    }

    override fun getItemCount(): Int = contactes.size

    /** Guarda les referències a les vistes de la fila per no buscar-les a cada bind. */
    inner class ContacteViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private val tvInicials: TextView = itemView.findViewById(R.id.tvInicials)
        private val tvNom: TextView = itemView.findViewById(R.id.tvNom)
        private val tvCiutat: TextView = itemView.findViewById(R.id.tvCiutat)
        private val tvCorreu: TextView = itemView.findViewById(R.id.tvCorreu)
        private val chkFavorit: CheckBox = itemView.findViewById(R.id.chkFavorit)

        fun bind(contacte: Contacte) {
            tvInicials.text = contacte.inicials
            tvNom.text = contacte.nom
            tvCiutat.text = contacte.ciutat
            tvCorreu.text = contacte.email

            itemView.setOnClickListener { onContacteClick(contacte) }

            // Sense això, en reciclar la fila el listener es dispararia sol i
            // marcaria el favorit del contacte equivocat.
            chkFavorit.setOnCheckedChangeListener(null)
            chkFavorit.isChecked = ContactesRepository.esFavorit(contacte.id)
            chkFavorit.setOnCheckedChangeListener { _, _ -> onFavoritClick(contacte) }
        }
    }
}
