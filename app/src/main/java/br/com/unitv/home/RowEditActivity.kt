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

class RowEditActivity : AppCompatActivity() {

    private lateinit var list: RecyclerView
    private var rowIndex = -1
    private lateinit var config: HomeConfig
    private var apps: List<AppInfo> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_row_edit)
        list = findViewById(R.id.app_list)
        list.layoutManager = LinearLayoutManager(this)
        rowIndex = intent.getIntExtra("row", -1)
    }

    override fun onResume() {
        super.onResume()
        config = HomePrefs.load(this)
        loadApps()

        val title = findViewById<TextView>(R.id.row_title)
        title.text = if (rowIndex in config.rows.indices) {
            config.rows[rowIndex].title
        } else {
            "Editar aplicativos"
        }

        list.adapter = AppAdapter(apps)
    }

    private fun loadApps() {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        apps = pm.queryIntentActivities(intent, 0)
            .mapNotNull {
                val pkg = it.activityInfo.packageName
                if (pkg == packageName) return@mapNotNull null
                AppInfo(it.loadLabel(pm).toString(), pkg, it.loadIcon(pm))
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase(Locale.getDefault()) }
    }

    private fun toggleApp(pkg: String) {
        if (rowIndex !in config.rows.indices) {
            Toast.makeText(this, "Fileira inválida", Toast.LENGTH_SHORT).show()
            return
        }
        val row = config.rows[rowIndex]
        if (pkg in row.packages) {
            row.packages.remove(pkg)
        } else {
            row.packages.add(pkg)
        }
        HomePrefs.save(this, config)
    }

    data class AppInfo(val label: String, val packageName: String, val icon: Drawable)

    inner class AppAdapter(private val data: List<AppInfo>) : RecyclerView.Adapter<AppVH>() {
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            AppVH(LayoutInflater.from(parent.context).inflate(R.layout.item_edit_app, parent, false))

        override fun getItemCount() = data.size
        override fun onBindViewHolder(holder: AppVH, position: Int) = holder.bind(data[position])
    }

    inner class AppVH(view: View) : RecyclerView.ViewHolder(view) {
        private val icon: ImageView = view.findViewById(R.id.icon)
        private val name: TextView = view.findViewById(R.id.name)
        private val checkbox: CheckBox = view.findViewById(R.id.selected)

        fun bind(app: AppInfo) {
            icon.setImageDrawable(app.icon)
            name.text = app.label
            checkbox.isChecked = rowIndex in config.rows.indices &&
                app.packageName in config.rows[rowIndex].packages
            itemView.isFocusable = true
            itemView.isClickable = true
            itemView.setOnClickListener {
                checkbox.toggle()
                toggleApp(app.packageName)
            }
        }
    }
}
