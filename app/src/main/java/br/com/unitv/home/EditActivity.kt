package br.com.unitv.home

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class EditActivity : AppCompatActivity() {

    private lateinit var adapter: RowAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit)

        val list = findViewById<RecyclerView>(R.id.list)
        list.layoutManager = LinearLayoutManager(this)
        adapter = RowAdapter()
        list.adapter = adapter

        findViewById<View>(R.id.add_row).setOnClickListener { addRow() }
        findViewById<View>(R.id.hidden_apps).setOnClickListener {
            startActivity(Intent(this, HiddenAppsActivity::class.java))
        }
        findViewById<View>(R.id.clear_featured).setOnClickListener {
            HomePrefs.setFeatured(this, null)
            Toast.makeText(this, "Destaque removido", Toast.LENGTH_SHORT).show()
        }

        refresh()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        adapter.submit(HomePrefs.rows(this))
    }

    private fun addRow() {
        val rows = HomePrefs.rows(this)
        rows.add(HomePrefs.Row("row_${System.currentTimeMillis()}", "Nova fileira", mutableListOf()))
        HomePrefs.save(this, rows)
        refresh()
    }

    inner class RowAdapter : RecyclerView.Adapter<RowAdapter.VH>() {
        private var rows = listOf<HomePrefs.Row>()

        fun submit(newRows: List<HomePrefs.Row>) {
            rows = newRows
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            return VH(LayoutInflater.from(parent.context).inflate(R.layout.item_edit_row, parent, false))
        }

        override fun getItemCount() = rows.size

        override fun onBindViewHolder(holder: VH, position: Int) {
            val row = rows[position]
            holder.title.text = row.title

            holder.apps.setOnClickListener {
                val i = Intent(this@EditActivity, RowEditActivity::class.java)
                i.putExtra("row_id", row.id)
                startActivity(i)
            }

            holder.rename.setOnClickListener {
                val input = EditText(this@EditActivity)
                input.setText(row.title)
                AlertDialog.Builder(this@EditActivity)
                    .setTitle("Renomear fileira")
                    .setView(input)
                    .setPositiveButton("Salvar") { _, _ ->
                        val updated = HomePrefs.rows(this@EditActivity)
                        val index = updated.indexOfFirst { it.id == row.id }
                        if (index >= 0) {
                            val newName = input.text.toString().ifBlank { "Fileira" }
                            updated[index] = updated[index].copy(title = newName)
                            HomePrefs.save(this@EditActivity, updated)
                        }
                        refresh()
                    }
                    .setNegativeButton("Cancelar", null)
                    .show()
            }

            holder.up.setOnClickListener {
                if (position > 0) {
                    val updated = HomePrefs.rows(this@EditActivity)
                    val item = updated.removeAt(position)
                    updated.add(position - 1, item)
                    HomePrefs.save(this@EditActivity, updated)
                    refresh()
                }
            }

            holder.down.setOnClickListener {
                if (position < rows.size - 1) {
                    val updated = HomePrefs.rows(this@EditActivity)
                    val item = updated.removeAt(position)
                    updated.add(position + 1, item)
                    HomePrefs.save(this@EditActivity, updated)
                    refresh()
                }
            }

            holder.delete.setOnClickListener {
                AlertDialog.Builder(this@EditActivity)
                    .setTitle("Excluir fileira")
                    .setMessage("Remover \"${row.title}\"?")
                    .setPositiveButton("Excluir") { _, _ ->
                        val updated = HomePrefs.rows(this@EditActivity).filter { it.id != row.id }.toMutableList()
                        HomePrefs.save(this@EditActivity, updated)
                        refresh()
                    }
                    .setNegativeButton("Cancelar", null)
                    .show()
            }
        }

        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            val title: TextView = v.findViewById(R.id.title)
            val apps: View = v.findViewById(R.id.apps)
            val rename: View = v.findViewById(R.id.rename)
            val up: View = v.findViewById(R.id.up)
            val down: View = v.findViewById(R.id.down)
            val delete: View = v.findViewById(R.id.delete)
        }
    }
}
