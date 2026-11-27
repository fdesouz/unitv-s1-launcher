package br.com.unitv.home

import android.animation.ObjectAnimator
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class HomeActivity : AppCompatActivity() {

    private lateinit var adapter: RowAdapter
    private var allApps = mutableListOf<AppInfo>()
    private var query = ""

    data class AppInfo(val label: String, val pkg: String)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        loadApps()

        val search = findViewById<EditText>(R.id.search)
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                query = s?.toString()?.trim()?.lowercase() ?: ""
                refresh()
            }
        })

        val rows = findViewById<RecyclerView>(R.id.rows)
        rows.layoutManager = LinearLayoutManager(this)
        adapter = RowAdapter()
        rows.adapter = adapter

        findViewById<View>(R.id.settings).setOnClickListener {
            startActivity(Intent(this, EditActivity::class.java))
        }

        refresh()
    }

    override fun onResume() {
        super.onResume()
        loadApps()
        refresh()
    }

    private fun loadApps() {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val list = pm.queryIntentActivities(intent, 0)
        val hidden = HomePrefs.hidden(this)
        allApps = list.mapNotNull {
            val pkg = it.activityInfo.packageName
            if (pkg == packageName || hidden.contains(pkg)) return@mapNotNull null
            AppInfo(pm.getApplicationLabel(it.activityInfo.applicationInfo).toString(), pkg)
        }.sortedBy { it.label.lowercase() }.toMutableList()
    }

    private fun visibleApps(): List<AppInfo> =
        if (query.isEmpty()) allApps else allApps.filter { it.label.lowercase().contains(query) }

    private fun refresh() {
        val rows = HomePrefs.rows(this).toMutableList()
        val visible = visibleApps()
        val favorites = HomePrefs.favorites(this)

        rows.forEach { row ->
            when (row.id) {
                "favorites" -> {
                    row.apps.clear()
                    row.apps.addAll(favorites)
                }
                "apps" -> {
                    row.apps.clear()
                    row.apps.addAll(visible.map { it.pkg })
                }
            }
        }

        val featuredPkg = HomePrefs.featured(this)
        val featuredApp = allApps.firstOrNull { it.pkg == featuredPkg }

        if (featuredApp != null) {
            findViewById<View>(R.id.hero).visibility = View.VISIBLE
            findViewById<TextView>(R.id.hero_name).text = featuredApp.label
            findViewById<ImageView>(R.id.hero_icon).setImageDrawable(
                packageManager.getApplicationIcon(featuredApp.pkg)
            )
            findViewById<View>(R.id.hero).setOnClickListener { openApp(featuredApp.pkg) }
            findViewById<View>(R.id.hero).setOnLongClickListener {
                showAppOptions(featuredApp.pkg)
                true
            }
        } else {
            findViewById<View>(R.id.hero).visibility = View.GONE
        }

        adapter.submit(rows, visible)
    }

    private fun openApp(pkg: String) {
        try {
            startActivity(packageManager.getLaunchIntentForPackage(pkg))
        } catch (e: Exception) {
            Toast.makeText(this, "Não foi possível abrir", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showAppOptions(pkg: String) {
        val isFavorite = HomePrefs.isFavorite(this, pkg)
        val favoriteLabel = if (isFavorite) "Remover dos favoritos" else "Adicionar aos favoritos"
        val options = arrayOf("Abrir", favoriteLabel, "Definir como destaque", "Ocultar aplicativo")

        AlertDialog.Builder(this)
            .setTitle("Opções do aplicativo")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> openApp(pkg)
                    1 -> {
                        val added = HomePrefs.toggleFavorite(this, pkg)
                        Toast.makeText(
                            this,
                            if (added) "Adicionado aos favoritos" else "Removido dos favoritos",
                            Toast.LENGTH_SHORT
                        ).show()
                        refresh()
                    }
                    2 -> {
                        HomePrefs.setFeatured(this, pkg)
                        refresh()
                    }
                    3 -> {
                        val hidden = HomePrefs.hidden(this)
                        hidden.add(pkg)
                        HomePrefs.setHidden(this, hidden)
                        loadApps()
                        refresh()
                    }
                }
            }
            .show()
    }

    inner class RowAdapter : RecyclerView.Adapter<RowAdapter.RowVH>() {
        private var rows = listOf<HomePrefs.Row>()
        private var apps = listOf<AppInfo>()

        fun submit(newRows: List<HomePrefs.Row>, newApps: List<AppInfo>) {
            rows = newRows
            apps = newApps
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RowVH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_row, parent, false)
            return RowVH(v)
        }

        override fun getItemCount() = rows.size

        override fun onBindViewHolder(holder: RowVH, position: Int) {
            val row = rows[position]
            holder.title.text = row.title
            holder.apps.layoutManager = LinearLayoutManager(this@HomeActivity, RecyclerView.HORIZONTAL, false)
            holder.apps.adapter = AppAdapter(row, apps)
        }

        inner class RowVH(v: View) : RecyclerView.ViewHolder(v) {
            val title: TextView = v.findViewById(R.id.title)
            val apps: RecyclerView = v.findViewById(R.id.apps)
        }
    }

    inner class AppAdapter(private val row: HomePrefs.Row, private val apps: List<AppInfo>) :
        RecyclerView.Adapter<AppAdapter.AppVH>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppVH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_app, parent, false)
            return AppVH(v)
        }

        override fun getItemCount(): Int {
            return if (row.id == "apps") apps.size else row.apps.size
        }

        override fun onBindViewHolder(holder: AppVH, position: Int) {
            val pkg = if (row.id == "apps") apps[position].pkg else row.apps[position]
            val pm = packageManager
            val info = try { pm.getApplicationInfo(pkg, 0) } catch (e: Exception) { return }
            holder.name.text = pm.getApplicationLabel(info).toString()
            holder.icon.setImageDrawable(pm.getApplicationIcon(pkg))

            holder.itemView.setOnFocusChangeListener { v, focused ->
                val scale = if (focused) 1.08f else 1.0f
                ObjectAnimator.ofFloat(v, View.SCALE_X, scale).setDuration(120).start()
                ObjectAnimator.ofFloat(v, View.SCALE_Y, scale).setDuration(120).start()
            }

            holder.itemView.setOnClickListener { openApp(pkg) }
            holder.itemView.setOnLongClickListener {
                showAppOptions(pkg)
                true
            }
        }

        inner class AppVH(v: View) : RecyclerView.ViewHolder(v) {
            val icon: ImageView = v.findViewById(R.id.icon)
            val name: TextView = v.findViewById(R.id.name)
        }
    }
}
