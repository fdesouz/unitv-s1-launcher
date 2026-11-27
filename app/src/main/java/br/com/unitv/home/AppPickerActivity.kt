package br.com.unitv.home

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class AppPickerActivity : AppCompatActivity() {

    private val selected = linkedSetOf<String>()
    private lateinit var adapter: AppAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_app_picker)

        adapter = AppAdapter()
        val list = findViewById<RecyclerView>(R.id.list)
        list.layoutManager = LinearLayoutManager(this)
        list.adapter = adapter

        findViewById<View>(R.id.confirm).setOnClickListener {
            val result = Intent()
            result.putStringArrayListExtra("selected", ArrayList(selected))
            setResult(RESULT_OK, result)
            finish()
        }

        refresh()
    }

    private fun refresh() {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(intent, 0)
            .filter { it.activityInfo.packageName != packageName }
            .map { AppInfo(pm.getApplicationLabel(it.activityInfo.applicationInfo).toString(), it.activityInfo.packageName) }
            .sortedBy { it.label.lowercase() }
        adapter.submit(apps)
    }

    data class AppInfo(val label: String, val pkg: String)

    inner class AppAdapter : RecyclerView.Adapter<AppAdapter.VH>() {
        private var apps = listOf<AppInfo>()

        fun submit(newApps: List<AppInfo>) {
            apps = newApps
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            return VH(LayoutInflater.from(parent.context).inflate(R.layout.item_picker_app, parent, false))
        }

        override fun getItemCount() = apps.size

        override fun onBindViewHolder(holder: VH, position: Int) {
            val app = apps[position]
            holder.name.text = app.label
            holder.check.isChecked = selected.contains(app.pkg)

            holder.itemView.setOnClickListener {
                if (selected.contains(app.pkg)) selected.remove(app.pkg) else selected.add(app.pkg)
                holder.check.isChecked = selected.contains(app.pkg)
            }
        }

        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            val name: TextView = v.findViewById(R.id.name)
            val check: CheckBox = v.findViewById(R.id.check)
        }
    }
}
