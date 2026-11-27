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

    private lateinit var list: RecyclerView
    private lateinit var config: HomeConfig

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit)
        list = findViewById(R.id.edit_rows)
        list.layoutManager = LinearLayoutManager(this)

        findViewById<View>(R.id.add_row).setOnClickListener { createRow() }
        findViewById<View>(R.id.featured_app).setOnClickListener {
            startActivity(Intent(this, AppPickerActivity::class.java))
        }
        findViewById<View>(R.id.hidden_apps).setOnClickListener {
            startActivity(Intent(this, HiddenAppsActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        config = HomePrefs.load(this)
        list.adapter = RowAdapter(config.rows)
    }

    private fun createRow() {
        val input = EditText(this)
        input.hint = "Nome da fileira"
        AlertDialog.Builder(this)
            .setTitle("Nova fileira")
            .setView(input)
            .setPositiveButton("Criar") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isEmpty()) {
                    Toast.makeText(this, "Digite um nome", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                config.rows.add(RowConfig(name, mutableListOf()))
                HomePrefs.save(this, config)
                list.adapter = RowAdapter(config.rows)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun editRow(position: Int) {
        startActivity(
            Intent(this, RowEditActivity::class.java).putExtra("row", position)
        )
    }

    private fun renameRow(position: Int) {
        val input = EditText(this)
        input.setText(config.rows[position].title)
        AlertDialog.Builder(this)
            .setTitle("Renomear fileira")
            .setView(input)
            .setPositiveButton("Salvar") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty()) {
                    config.rows[position] = config.rows[position].copy(title = name)
                    HomePrefs.save(this, config)
                    list.adapter = RowAdapter(config.rows)
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun deleteRow(position: Int) {
        AlertDialog.Builder(this)
            .setTitle("Excluir fileira")
            .setMessage("Remover \"${config.rows[position].title}\" da Home?")
            .setPositiveButton("Excluir") { _, _ ->
                config.rows.removeAt(position)
                HomePrefs.save(this, config)
                list.adapter = RowAdapter(config.rows)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun moveRow(position: Int, delta: Int) {
        val target = position + delta
        if (target !in config.rows.indices) return
        val row = config.rows.removeAt(position)
        config.rows.add(target, row)
        HomePrefs.save(this, config)
        list.adapter = RowAdapter(config.rows)
    }

    inner class RowAdapter(private val data: List<RowConfig>) : RecyclerView.Adapter<RowVH>() {
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            RowVH(LayoutInflater.from(parent.context).inflate(R.layout.item_edit_row, parent, false))

        override fun getItemCount() = data.size
        override fun onBindViewHolder(holder: RowVH, position: Int) = holder.bind(data[position], position)
    }

    inner class RowVH(view: View) : RecyclerView.ViewHolder(view) {
        private val title: TextView = view.findViewById(R.id.row_title)
        private val count: TextView = view.findViewById(R.id.row_count)

        fun bind(row: RowConfig, position: Int) {
            title.text = row.title
            count.text = "${row.packages.size} aplicativo(s)"
            itemView.isFocusable = true
            itemView.isClickable = true
            itemView.isLongClickable = true
            itemView.setOnClickListener { editRow(position) }
            itemView.setOnLongClickListener {
                AlertDialog.Builder(this@EditActivity)
                    .setTitle(row.title)
                    .setItems(arrayOf("Editar apps", "Renomear", "Mover para cima", "Mover para baixo", "Excluir fileira")) { _, which ->
                        when (which) {
                            0 -> editRow(position)
                            1 -> renameRow(position)
                            2 -> moveRow(position, -1)
                            3 -> moveRow(position, 1)
                            4 -> deleteRow(position)
                        }
                    }
                    .show()
                true
            }
        }
    }
}
