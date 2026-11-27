package br.com.unitv.home

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class HiddenAppsActivity : AppCompatActivity() {

    private lateinit var adapter: AppAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_hidden_apps)

        adapter = AppAdapter()
        val list = findViewById<RecyclerView>(R.id.list)
        list.layoutManager = LinearLayoutManager(this)
        list.adapter = adapter

        refresh()
    }

    private fun refresh() {
        adapter.submit(HomePrefs.hidden(this).toList())
    }

    inner class AppAdapter : RecyclerView.Adapter<AppAdapter.VH>() {
        private var apps = listOf<String>()

        fun submit(newApps: List<String>) {
            apps = newApps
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
                val hidden = HomePrefs.hidden(this@HiddenAppsActivity)
                hidden.remove(pkg)
                HomePrefs.setHidden(this@HiddenAppsActivity, hidden)
                refresh()
                Toast.makeText(this@HiddenAppsActivity, "Aplicativo restaurado", Toast.LENGTH_SHORT).show()
            }
        }

        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            val name: TextView = v.findViewById(R.id.name)
        }
    }
}
