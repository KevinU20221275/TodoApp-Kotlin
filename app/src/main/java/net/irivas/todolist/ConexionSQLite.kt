package net.irivas.todolist

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class ConexionSQLite(
    private val context: Context,
    private val name: String = "todolist.db",
    private val factory: SQLiteDatabase.CursorFactory? = null,
    private val version: Int = 1
) : SQLiteOpenHelper(context, name, factory, version) {
    companion object {
        const val TABLE_NAME = "tareas"
        const val COLUMN_ID = "id"
        const val COLUMN_TITULO = "titulo"
        const val COLUMN_DESCRIPCION = "descripcion"
        const val COLUMN_ESTADO = "estado"
    }
    override fun onCreate(db: SQLiteDatabase) {
        val createTableSQL = """
         CREATE TABLE $TABLE_NAME (
         $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
         $COLUMN_TITULO TEXT NOT NULL,
         $COLUMN_DESCRIPCION TEXT,
         $COLUMN_ESTADO INTEGER DEFAULT 0
         )
         """.trimIndent()
         db.execSQL(createTableSQL)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_NAME")
        onCreate(db)
    }
    fun insertarTarea(db: SQLiteDatabase, titulo: String, descripcion: String, estado: Int = 0) {
        val insertSQL = "INSERT INTO $TABLE_NAME ($COLUMN_TITULO, $COLUMN_DESCRIPCION, $COLUMN_ESTADO) VALUES (?, ?, ?)"
        db.execSQL(insertSQL, arrayOf(titulo, descripcion, estado))
    }

    fun obtenerTodasTareas(db: SQLiteDatabase): List<Tarea> {
        val cursor = db.rawQuery("SELECT * FROM $TABLE_NAME", null)
        val tareas = mutableListOf<Tarea>()

        cursor.use {
            if (it.moveToFirst()) {
                do {
                    val id =
                        it.getInt(it.getColumnIndexOrThrow(COLUMN_ID))
                    val titulo =
                        it.getString(it.getColumnIndexOrThrow(COLUMN_TITULO))
                    val descripcion =
                        it.getString(it.getColumnIndexOrThrow(COLUMN_DESCRIPCION))
                    val estado =
                        it.getInt(it.getColumnIndexOrThrow(COLUMN_ESTADO))
                    tareas.add(Tarea(id, titulo, descripcion, estado == 1))
                } while (it.moveToNext())
            }
        }
        return tareas
    }

    fun actualizarEstadoTarea(db: SQLiteDatabase, id: Int, estado: Int)
    {
        val updateSQL = "UPDATE $TABLE_NAME SET $COLUMN_ESTADO = ? WHERE $COLUMN_ID = ?"
        db.execSQL(updateSQL, arrayOf(estado, id))
    }
}
data class Tarea(
    val id: Int,
    val titulo: String,
    val descripcion: String,
    val completada: Boolean
)