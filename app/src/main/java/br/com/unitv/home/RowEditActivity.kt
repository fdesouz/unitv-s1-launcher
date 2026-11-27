package br.com.unitv.home

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class RowEditActivity : AppCompatActivity() {

    private lateinit var rowId: String
    private lateinit var adapter: AppAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_row_edit)

        rowId = intent.getStringExtra("row_id") ?: ""
        adapter = AppAdapter()

        val list = findViewById<RecyclerView>(R.id.list)
        list.layoutManager = LinearLayoutManager(this)
        list.adapter = adapter

        findViewById<View>(R.id.add_apps).setOnClickListener {
            val i = Intent(this, AppPickerActivity::class.java)
            startActivityForResult(i, 10)
        }

        refresh()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 10 && resultCode == RESULT_OK) {
            val selected = data?.getStringArrayListExtra("selected") ?: return
            val rows = HomePrefs.rows(this)
            val row = rows.firstOrNull { it.id == rowId } ?: return
            for (pkg in selected) if (!row.apps.contains(pkg)) row.apps.add(pkg)
            HomePrefs.save(this, rows)
            refresh()
            Toast.makeText(this, "${selected.size} aplicativo(s) adicionado(s)", Toast.LENGTH_SHORT).show()
        }
    }

    private fun refresh() {
        val row = HomePrefs.rows(this).firstOrNull { it.id == rowId }
        findViewById<TextView>(R.id.title).text = row?.title ?: "Fileira"
        adapter.submit(row?.apps ?: mutableListOf())
    }

    inner class AppAdapter : RecyclerView.Adapter<AppAdapter.VH>() {
        private var apps = mutableListOf<String>()

        fun submit(newApps: List<String>) {
            apps = newApps.toMutableList()
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            return VH(LayoutInflater.from(parent.context).inflate(R.layout.item_manage_app, parent, false))
        }

        override fun getItemCount() = apps.size

        override fun onBindViewHolder(holder: VH, position: Int) {
            val pkg = apps[position]
            val pm = packageManager
            val info = try { pm.getApplicationInfo(pkg, 0) } catch (e: Exception) { return }
            holder.name.text = pm.getApplicationLabel(info).toString()

            holder.itemView.setOnClickListener {
                val rows = HomePrefs.rows(this@RowEditActivity)
                val row = rows.firstOrNull { it.id == rowId } ?: return@setOnClickListener
                row.apps.remove(pkg)
                HomePrefs.save(this@RowEditActivity, rows)
                refresh()
                Toast.makeText(this@RowEditActivity, "Removido da fileira", Toast.LENGTH_SHORT).show()
            }
        }

        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            val name: TextView = v.findViewById(R.id.name)
        }
    }
}
