package net.irivas.todolist

import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {
    private lateinit var dbHelper: ConexionSQLite
    private lateinit var recyclerTareas: RecyclerView
    private lateinit var adapter: TareaAdapter
    private lateinit var etBusqueda: EditText
    private lateinit var btnAgregar: ImageButton
    private var listaTareas: List<Tarea> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        dbHelper = ConexionSQLite(this)
        recyclerTareas = findViewById(R.id.recycler_tareas)
        recyclerTareas.layoutManager = LinearLayoutManager(this)

        etBusqueda = findViewById(R.id.et_busqueda)
        btnAgregar = findViewById(R.id.btn_agregar)

        btnAgregar.setOnClickListener {
            mostrarDialogoAgregar()
        }

        etBusqueda.addTextChangedListener(object: TextWatcher {
            override fun afterTextChanged(s: Editable?) = filtrarTareas(s.toString())
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        lifecycleScope.launch {
            if (!tareaExisteAsync("Tarea 1")) {
                insertarTareaAsync("Tarea 1", "Descripción 1")
            }
            if (!tareaExisteAsync("Tarea 2")) {
                insertarTareaAsync("Tarea 2", "Descripción 2")
            }
            actualizarLista()
        }
    }

    private fun mostrarDialogoAgregar() {
        val builder = AlertDialog.Builder(this)
        val view = layoutInflater.inflate(R.layout.dialog_nueva_tarea, null)
        val etTitulo = view.findViewById<EditText>(R.id.et_titulo)
        val etDescripcion = view.findViewById<EditText>(R.id.et_descripcion)
        etTitulo.requestFocus()

        builder.setView(view)

        val dialog = builder.create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.show()

        // Botones personalizados dentro del AlertDialog
        val btnGuardar = Button(this).apply {
            text = "Guardar"
            setBackgroundColor(Color.parseColor("#007d4d"))
            setTextColor(Color.WHITE)
            setPadding(16, 8, 16, 8)
        }

        val btnCancelar = Button(this).apply {
            text = "Cancelar"
            setBackgroundColor(Color.LTGRAY)
            setTextColor(Color.BLACK)
            setPadding(16, 8, 16, 8)
        }

        // Colocamos los botones en LinearLayout dentro del dialog
        val layoutBotones = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            addView(btnCancelar)
            addView(btnGuardar)
            setPadding(0, 16, 0, 0)
        }

        (view as LinearLayout).addView(layoutBotones)

        btnCancelar.setOnClickListener { dialog.dismiss() }

        btnGuardar.setOnClickListener {
            val titulo = etTitulo.text.toString().trim()
            val descripcion = etDescripcion.text.toString().trim()
            if (titulo.isEmpty() || descripcion.isEmpty()) {
                Toast.makeText(this, "Completa todos los campos", Toast.LENGTH_SHORT).show()
            } else {
                lifecycleScope.launch {
                    insertarTareaAsync(titulo, descripcion)
                    actualizarLista()
                    runOnUiThread {
                        etTitulo.setText("")
                        etDescripcion.setText("")
                        etTitulo.requestFocus()
                        Toast.makeText(this@MainActivity, "Tarea agregada ✅", Toast.LENGTH_SHORT).show()
                    }
                }
                dialog.dismiss()
            }
        }
    }


    private fun filtrarTareas(query: String?) {
        if (query.isNullOrBlank()) {
            adapter.actualizarLista(listaTareas)
            return
        }

        val texto = query.trim().lowercase()

        val filtradas = listaTareas.filter { tarea ->
            val estado = if (tarea.completada) "completado" else "pendiente"
            tarea.titulo.lowercase().contains(texto) ||
                    tarea.descripcion.lowercase().contains(texto) ||
                    estado.contains(texto)
        }

        adapter.actualizarLista(filtradas)
    }


    private suspend fun tareaExisteAsync(titulo: String): Boolean {
        return withContext(Dispatchers.IO) {
            dbHelper.readableDatabase.use { db ->
                val cursor = db.rawQuery("SELECT COUNT(*) FROM ${ConexionSQLite.TABLE_NAME} WHERE ${ConexionSQLite.COLUMN_TITULO} =?", arrayOf(titulo))
                cursor.moveToFirst()
                val count = cursor.getInt(0)
                cursor.close()
                count > 0
            }
        }
    }
    private fun actualizarLista() {
        lifecycleScope.launch {
            listaTareas = obtenerTareasAsync()
            runOnUiThread {
                adapter = TareaAdapter(listaTareas) { tarea, completada
                    ->
                    toggleEstado(tarea.id, completada)
                }
                recyclerTareas.adapter = adapter
            }
        }
    }

    private fun toggleEstado(id: Int, completada: Boolean) {
        lifecycleScope.launch {
            actualizarEstadoAsync(id, if (completada) 1 else 0)
            actualizarLista()
        }
    }
    private suspend fun actualizarEstadoAsync(id: Int, estado: Int) {
        withContext(Dispatchers.IO) {
            dbHelper.writableDatabase.use { db ->
                dbHelper.actualizarEstadoTarea(db, id, estado)
            }
        }
    }
    private suspend fun insertarTareaAsync(titulo: String, descripcion:
    String) {
        withContext(Dispatchers.IO) {
            dbHelper.writableDatabase.use { db ->
                dbHelper.insertarTarea(db, titulo, descripcion)
            }
        }
    }
    private suspend fun obtenerTareasAsync(): List<Tarea> {
        return withContext(Dispatchers.IO) {
            dbHelper.readableDatabase.use { db ->
                dbHelper.obtenerTodasTareas(db)
            }
        }
    }

    class TareaAdapter(
        private var tareas: List<Tarea>,
        private val onToggle: (Tarea, Boolean) -> Unit
    ) : RecyclerView.Adapter<TareaAdapter.TareaViewHolder>() {

        fun actualizarLista(nuevasTareas: List<Tarea>) {
            tareas = nuevasTareas
            notifyDataSetChanged()
        }

        class TareaViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val cbCompletada: CheckBox = view.findViewById(R.id.cb_completada)
            val tvTitulo: TextView = view.findViewById(R.id.tv_titulo)
            val tvDescripcion: TextView = view.findViewById(R.id.tv_descripcion)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TareaViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_tarea, parent, false)
            return TareaViewHolder(view)
        }

        override fun onBindViewHolder(holder: TareaViewHolder, position: Int) {
            val tarea = tareas[position]
            holder.tvTitulo.text = tarea.titulo
            holder.tvDescripcion.text = tarea.descripcion
            holder.cbCompletada.isChecked = tarea.completada
            holder.cbCompletada.text = if (tarea.completada) "Completado" else "Pendiente"
            holder.cbCompletada.setOnCheckedChangeListener { _, isChecked ->
                onToggle(tarea, isChecked)
            }
        }
        override fun getItemCount() = tareas.size
    }
}