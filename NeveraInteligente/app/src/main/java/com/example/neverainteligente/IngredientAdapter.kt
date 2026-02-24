package com.example.neverainteligente

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Locale


// ADAPTADOR DEL RECYCLER VIEW
// Se encarga de convertir la lista de ingredientes en tarjetas (cards)
// que se pueden mostrar en la pantalla.
class IngredientAdapter(
    private var items: List<IngredientItem>,               // Lista de ingredientes
    private val onItemClick: (IngredientItem) -> Unit,    // Función cuando clicas el item → Editar
    private val onDeleteClick: (IngredientItem) -> Unit   // Función cuando clicas borrar
) : RecyclerView.Adapter<IngredientAdapter.IngredientViewHolder>() {

    // DATA CLASS: representación de un elemento en la lista
    // - id: id del documento en Firestore
    // - ingredient: el objeto Ingredient con todos los datos
    data class IngredientItem(
        val id: String,
        val ingredient: Ingredient
    )

    // Esta clase representa cada tarjeta (item) del RecyclerView.
    // Aquí guardamos las vistas y decimos qué pasa cuando se hace clic.
    inner class IngredientViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        // Estos son los textos y el botón que tenemos en item_ingredient.xml
        val nameText: TextView = itemView.findViewById(R.id.nameTextView)
        val quantityText: TextView = itemView.findViewById(R.id.quantityTextView)
        val expirationText: TextView = itemView.findViewById(R.id.expirationTextView)
        val deleteButton: ImageButton = itemView.findViewById(R.id.deleteButton)

        init {

            // Cuando se toca la tarjeta completa → editar ingrediente
            itemView.setOnClickListener {

                // Posición del elemento tocado
                val pos = adapterPosition

                // Si la posición es válida, avisamos a la actividad
                if (pos != RecyclerView.NO_POSITION) {
                    onItemClick(items[pos])
                }
            }

            // Cuando se toca el botón de borrar → eliminar ingrediente
            deleteButton.setOnClickListener {

                val pos = adapterPosition

                // Si la posición es válida, enviamos el ingrediente a borrar
                if (pos != RecyclerView.NO_POSITION) {
                    onDeleteClick(items[pos])
                }
            }
        }
    }

    // Se ejecuta cuando el RecyclerView necesita crear una tarjeta nueva.
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): IngredientViewHolder {

        // Carga visual de la card
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_ingredient, parent, false)

        return IngredientViewHolder(view)
    }

    // Aquí rellenamos los textos de nombre, cantidad, fecha…
    override fun onBindViewHolder(holder: IngredientViewHolder, position: Int) {

        val item = items[position]    // IngredientItem completo
        val ing = item.ingredient     // Solo el objeto Ingredient

        // Nombre del ingrediente
        holder.nameText.text = ing.name ?: "(sin nombre)"

        // Cantidad + unidad formateado
        val quantity = ing.quantity ?: 0
        val unit = ing.unit ?: ""

        holder.quantityText.text =
            if (unit.isNotEmpty()) "Cantidad: $quantity $unit"
            else "Cantidad: $quantity"

        // Fecha de caducidad, si existe
        val ts = ing.expiration
        holder.expirationText.text = if (ts != null) {

            val date = ts.toDate() // Convertir Timestamp → Date
            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

            "Caduca: ${sdf.format(date)}"

        } else {
            "Sin fecha de caducidad"
        }
    }

    // Devuelve cuántos elementos hay en la lista.
    override fun getItemCount(): Int = items.size

    // Esta función actualiza la lista que se muestra en el RecyclerView.
    // Se usa cuando cargamos ingredientes nuevos desde Firestore.
    fun updateData(newItems: List<IngredientItem>) {

        // Guardamos la nueva lista dentro del adaptador
        items = newItems

        // Le decimos al RecyclerView que la lista ha cambiado
        // y que debe volver a dibujar todos los elementos.
        notifyDataSetChanged()
    }
}
