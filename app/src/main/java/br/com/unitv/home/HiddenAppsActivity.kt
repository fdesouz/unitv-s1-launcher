package br.com.unitv.home

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.Locale

class HiddenAppsActivity : AppCompatActivity() {

    private lateinit var list: RecyclerView
    private lateinit var config: HomeConfig

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_hidden_apps)
        list = findViewById(R.id.hidden_list)
        list.layoutManager = LinearLayoutManager(this)
    }

    override fun onResume() {
        super.onResume()
        config = HomePrefs.load(this)
        list.adapter = HiddenAdapter(loadHiddenApps())
    }

    private fun loadHiddenApps(): List<HiddenApp> {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .mapNotNull {
                val pkg = it.activityInfo.packageName
                if (pkg == packageName || !config.hidden.contains(pkg)) return@mapNotNull null
                HiddenApp(it.loadLabel(pm).toString(), pkg, it.loadIcon(pm))
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase(Locale.getDefault()) }
    }

    private fun restore(app: HiddenApp) {
        config.hidden.remove(app.packageName)
        HomePrefs.save(this, config)
        Toast.makeText(this, "${app.label} está visível novamente", Toast.LENGTH_SHORT).show()
        onResume()
    }

    data class HiddenApp(val label: String, val packageName: String, val icon: Drawable)

    inner class HiddenAdapter(private val data: List<HiddenApp>) : RecyclerView.Adapter<HiddenVH>() {
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            HiddenVH(LayoutInflater.from(parent.context).inflate(R.layout.item_edit_app, parent, false))

        override fun getItemCount() = data.size
        override fun onBindViewHolder(holder: HiddenVH, position: Int) = holder.bind(data[position])
    }

    inner class HiddenVH(view: View) : RecyclerView.ViewHolder(view) {
        private val icon: ImageView = view.findViewById(R.id.icon)
        private val name: TextView = view.findViewById(R.id.name)
        private val checkbox: CheckBox = view.findViewById(R.id.selected)

        fun bind(app: HiddenApp) {
            icon.setImageDrawable(app.icon)
            name.text = app.label
            checkbox.isChecked = true
            checkbox.text = "Oculto"
            itemView.isFocusable = true
            itemView.isClickable = true
            itemView.setOnClickListener { restore(app) }
        }
    }
}
