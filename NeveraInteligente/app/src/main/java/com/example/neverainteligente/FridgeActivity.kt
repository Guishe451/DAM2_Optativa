package com.example.neverainteligente

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.neverainteligente.IngredientAdapter.IngredientItem
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar
import java.util.Date

class FridgeActivity : AppCompatActivity() {

    // FirebaseAuth y Firestore usando getters (más simple que lateinit)
    private val auth: FirebaseAuth
        get() = FirebaseAuth.getInstance()

    private val db: FirebaseFirestore
        get() = FirebaseFirestore.getInstance()

    // Referencia a la colección de ingredientes del usuario actual
    private val ingredientsRef
        get() = db.collection("users")
            .document(auth.currentUser!!.uid)
            .collection("ingredients")

    // Vistas del formulario
    private lateinit var nameEditText: EditText
    private lateinit var quantityEditText: EditText
    private lateinit var unitSpinner: Spinner
    private lateinit var categorySpinner: Spinner
    private lateinit var expirationEditText: EditText
    private lateinit var saveButton: Button
    private lateinit var clearButton: Button
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: IngredientAdapter

    // Variables para edición
    private var selectedItem: IngredientItem? = null
    private var selectedExpiration: Timestamp? = null


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_fridge)

        // Si no hay usuario, salir
        if (auth.currentUser == null) {
            Toast.makeText(this, "No hay usuario logueado", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        // Conectar las vistas del XML
        nameEditText = findViewById(R.id.nameEditText)
        quantityEditText = findViewById(R.id.quantityEditText)
        unitSpinner = findViewById(R.id.unitSpinner)
        categorySpinner = findViewById(R.id.categorySpinner)
        expirationEditText = findViewById(R.id.expirationEditText)
        saveButton = findViewById(R.id.saveButton)
        clearButton = findViewById(R.id.clearButton)
        recyclerView = findViewById(R.id.ingredientsRecyclerView)

        // Cargar opciones de los spinners
        setupSpinners()

        // Al pulsar el campo de fecha → mostrar calendario
        expirationEditText.setOnClickListener { showDatePicker() }

        // Preparar RecyclerView
        adapter = IngredientAdapter(
            items = emptyList(),
            onItemClick = { item -> fillFormForEdit(item) },
            onDeleteClick = { item -> confirmDelete(item) }
        )

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        // Botón guardar
        saveButton.setOnClickListener { saveIngredient() }

        // Botón limpiar formulario
        clearButton.setOnClickListener { clearForm() }

        // Cargar lista desde Firestore
        loadIngredients()
    }

    // Configuración de spinners
    private fun setupSpinners() {
        val unitAdapter = ArrayAdapter.createFromResource(
            this,
            R.array.unit_array,
            android.R.layout.simple_spinner_item
        )

        unitAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        unitSpinner.adapter = unitAdapter

        val categoryAdapter = ArrayAdapter.createFromResource(
            this,
            R.array.category_array,
            android.R.layout.simple_spinner_item
        )

        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        categorySpinner.adapter = categoryAdapter
    }

    // Mostrar selector de fecha
    private fun showDatePicker() {
        val calendar = Calendar.getInstance()

        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        DatePickerDialog(this, { _, y, m, d ->

            val cal = Calendar.getInstance()
            cal.set(y, m, d, 0, 0, 0)
            selectedExpiration = Timestamp(cal.time)

            expirationEditText.setText("$d/${m + 1}/$y")

        }, year, month, day).show()
    }

    // Rellenar formulario para editar un ingrediente
    private fun fillFormForEdit(item: IngredientItem) {

        // Guardo el ingrediente que estamos editando
        selectedItem = item

        // Rellenamos los campos de texto
        nameEditText.setText(item.ingredient.name)
        quantityEditText.setText(item.ingredient.quantity?.toString())

        // Seleccionar unidad en el spinner
        val unit = item.ingredient.unit
        if (unit != null) {
            val position = (unitSpinner.adapter as ArrayAdapter<String>).getPosition(unit)
            unitSpinner.setSelection(position)
        }

        // Seleccionar categoría en el spinner
        val category = item.ingredient.category
        if (category != null) {
            val position = (categorySpinner.adapter as ArrayAdapter<String>).getPosition(category)
            categorySpinner.setSelection(position)
        }

        // Mostrar la fecha de caducidad si existe
        selectedExpiration = item.ingredient.expiration

        if (selectedExpiration != null) {
            val date = selectedExpiration!!.toDate()
            val cal = Calendar.getInstance()
            cal.time = date

            val day = cal.get(Calendar.DAY_OF_MONTH)
            val month = cal.get(Calendar.MONTH) + 1
            val year = cal.get(Calendar.YEAR)

            expirationEditText.setText("$day/$month/$year")
        } else {
            expirationEditText.setText("")
        }

        Toast.makeText(this, "Ingrediente cargado para editar", Toast.LENGTH_SHORT).show()
    }

    // Guardar ingrediente nuevo o editado
    private fun saveIngredient() {

        val name = nameEditText.text.toString().trim()
        val quantityString = quantityEditText.text.toString().trim()

        if (name.isEmpty() || quantityString.isEmpty()) {
            Toast.makeText(this, "Rellena nombre y cantidad", Toast.LENGTH_LONG).show()
            return
        }

        val quantity = quantityString.toIntOrNull()

        if (quantity == null) {
            Toast.makeText(this, "La cantidad debe ser un número", Toast.LENGTH_LONG).show()
            return
        }

        // Crear objeto ingrediente
        val ingredient = Ingredient().apply {
            this.name = name
            this.quantity = quantity
            this.unit = unitSpinner.selectedItem.toString()
            this.category = categorySpinner.selectedItem.toString()
            this.expiration = selectedExpiration
            this.addedAt = Timestamp.now()
        }

        // Si no hay seleccionado, crear nuevo
        if (selectedItem == null) {

            ingredientsRef.add(ingredient)
                .addOnSuccessListener {
                    Toast.makeText(this, "Ingrediente añadido", Toast.LENGTH_SHORT).show()
                    clearForm()
                    loadIngredients()
                }

        } else {

            // Si sí hay seleccionado, actualizar existente
            ingredientsRef.document(selectedItem!!.id)
                .set(ingredient)
                .addOnSuccessListener {
                    Toast.makeText(this, "Ingrediente actualizado", Toast.LENGTH_SHORT).show()
                    clearForm()
                    loadIngredients()
                }
        }
    }

    // Pantalla Confirmación para borrar ingrediente
    private fun confirmDelete(item: IngredientItem) {

        AlertDialog.Builder(this)
            .setTitle("Eliminar ingrediente")
            .setMessage("¿Seguro que quieres eliminar este ingrediente?")
            .setPositiveButton("Eliminar") { _, _ ->

                ingredientsRef.document(item.id)
                    .delete()
                    .addOnSuccessListener {
                        if (selectedItem?.id == item.id) clearForm()
                        loadIngredients()
                    }
            }
            .setNegativeButton("Cancelar") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    // Limpiar campos del formulario
    private fun clearForm() {
        nameEditText.setText("")
        quantityEditText.setText("")
        unitSpinner.setSelection(0)
        categorySpinner.setSelection(0)
        expirationEditText.setText("")
        selectedItem = null
        selectedExpiration = null
    }

    // Esta función carga los ingredientes de Firestore y los muestra en la lista.
    private fun loadIngredients() {

        // Pedimos a Firestore todos los ingredientes del usuario
        ingredientsRef.get()
            .addOnSuccessListener { snapshot ->

                // Lista donde guardaremos los ingredientes
                val list = ArrayList<IngredientItem>()

                // Por cada documento encontrado en Firestore
                for (doc in snapshot.documents) {

                    // Convertimos el documento en un objeto Ingredient
                    val ing = doc.toObject(Ingredient::class.java)

                    // Si no existe por algún error, creamos uno vacío
                    val ingredient = ing ?: Ingredient()

                    // Creamos el objeto que usará el RecyclerView
                    val item = IngredientItem(doc.id, ingredient)

                    // Lo añadimos a la lista
                    list.add(item)
                }

                // Actualizamos la lista en pantalla
                adapter.updateData(list)
            }
            .addOnFailureListener {
                // Si falla, mostramos un mensaje
                Toast.makeText(this, "No se pudieron cargar los ingredientes", Toast.LENGTH_SHORT).show()
            }
    }

}
