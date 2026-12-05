package br.com.unitv.home

import android.animation.ObjectAnimator
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.text.format.DateFormat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.Date

class HomeActivity : AppCompatActivity() {

    private lateinit var dockAdapter: DockAdapter
    private lateinit var gridAdapter: GridAdapter
    private var allApps = mutableListOf<AppInfo>()
    private var query = ""

    data class AppInfo(val label: String, val pkg: String)

    private val clockHandler = Handler(Looper.getMainLooper())
    private val clockRunnable = object : Runnable {
        override fun run() {
            updateClock()
            clockHandler.postDelayed(this, 30_000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        loadApps()

        val dock = findViewById<RecyclerView>(R.id.dock)
        dock.layoutManager = LinearLayoutManager(this, RecyclerView.HORIZONTAL, false)
        dockAdapter = DockAdapter()
        dock.adapter = dockAdapter

        val grid = findViewById<RecyclerView>(R.id.apps_grid)
        grid.layoutManager = GridLayoutManager(this, 6)
        gridAdapter = GridAdapter()
        grid.adapter = gridAdapter

        findViewById<View>(R.id.settings).setOnClickListener {
            startActivity(Intent(this, EditActivity::class.java))
        }

        val search = findViewById<EditText>(R.id.search)
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                query = s?.toString()?.trim()?.lowercase() ?: ""
                refresh()
            }
        })

        refresh()
    }

    override fun onResume() {
        super.onResume()
        loadApps()
        refresh()
        clockHandler.post(clockRunnable)
    }

    override fun onPause() {
        super.onPause()
        clockHandler.removeCallbacks(clockRunnable)
    }

    private fun updateClock() {
        val now = Date()
        findViewById<TextView>(R.id.clock).text =
            DateFormat.getTimeFormat(this).format(now)
        findViewById<TextView>(R.id.date).text =
            DateFormat.getDateFormat(this).format(now)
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

    private fun refresh() {
        val favorites = HomePrefs.favorites(this)
            .mapNotNull { pkg -> allApps.firstOrNull { it.pkg == pkg } }

        val visible = if (query.isEmpty()) allApps
        else allApps.filter { it.label.lowercase().contains(query) }

        dockAdapter.submit(favorites)
        gridAdapter.submit(visible)
        updateClock()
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
                        HomePrefs.toggleFavorite(this, pkg)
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

    private fun glowColor(drawable: Drawable?): Int {
        if (drawable == null) return Color.parseColor("#4C8DFF")
        return try {
            val bitmap = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, 24, 24)
            drawable.draw(canvas)

            var r = 0
            var g = 0
            var b = 0
            var count = 0

            for (x in 0 until 24) {
                for (y in 0 until 24) {
                    val pixel = bitmap.getPixel(x, y)
                    if (Color.alpha(pixel) > 40) {
                        r += Color.red(pixel)
                        g += Color.green(pixel)
                        b += Color.blue(pixel)
                        count++
                    }
                }
            }

            bitmap.recycle()

            if (count == 0) Color.parseColor("#4C8DFF")
            else Color.rgb(
                (r / count).coerceIn(80, 240),
                (g / count).coerceIn(80, 240),
                (b / count).coerceIn(80, 240)
            )
        } catch (e: Exception) {
            Color.parseColor("#4C8DFF")
        }
    }

    private fun applyFocus(holder: AppVH, focused: Boolean, color: Int) {
        val scale = if (focused) 1.16f else 1.0f
        ObjectAnimator.ofFloat(holder.itemView, View.SCALE_X, scale).setDuration(150).start()
        ObjectAnimator.ofFloat(holder.itemView, View.SCALE_Y, scale).setDuration(150).start()

        if (focused) {
            holder.itemView.background?.setTint(Color.argb(110, Color.red(color), Color.green(color), Color.blue(color)))
            holder.itemView.foreground?.setTint(color)
            holder.name.visibility = View.VISIBLE
        } else {
            holder.itemView.background?.setTint(Color.TRANSPARENT)
            holder.itemView.foreground?.setTint(Color.TRANSPARENT)
            holder.name.visibility = View.GONE
        }
    }

    private fun applyDockFocus(holder: DockVH, focused: Boolean, color: Int) {
        val scale = if (focused) 1.18f else 1.0f
        ObjectAnimator.ofFloat(holder.itemView, View.SCALE_X, scale).setDuration(150).start()
        ObjectAnimator.ofFloat(holder.itemView, View.SCALE_Y, scale).setDuration(150).start()

        if (focused) {
            holder.itemView.background?.setTint(Color.argb(120, Color.red(color), Color.green(color), Color.blue(color)))
            holder.itemView.foreground?.setTint(color)
        } else {
            holder.itemView.background?.setTint(Color.TRANSPARENT)
            holder.itemView.foreground?.setTint(Color.TRANSPARENT)
        }
    }

    inner class DockAdapter : RecyclerView.Adapter<DockAdapter.DockVH>() {
        private var apps = listOf<AppInfo>()

        fun submit(newApps: List<AppInfo>) {
            apps = newApps
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DockVH {
            return DockVH(LayoutInflater.from(parent.context).inflate(R.layout.item_dock_app, parent, false))
        }

        override fun getItemCount() = apps.size

        override fun onBindViewHolder(holder: DockVH, position: Int) {
            val app = apps[position]
            val pm = packageManager
            holder.icon.setImageDrawable(pm.getApplicationIcon(app.pkg))

            val color = glowColor(pm.getApplicationIcon(app.pkg))
            holder.itemView.setOnFocusChangeListener { _, focused -> applyDockFocus(holder, focused, color) }
            holder.itemView.setOnClickListener { openApp(app.pkg) }
            holder.itemView.setOnLongClickListener {
                showAppOptions(app.pkg)
                true
            }
        }

        inner class DockVH(v: View) : RecyclerView.ViewHolder(v) {
            val icon: ImageView = v.findViewById(R.id.icon)
        }
    }

    inner class GridAdapter : RecyclerView.Adapter<GridAdapter.AppVH>() {
        private var apps = listOf<AppInfo>()

        fun submit(newApps: List<AppInfo>) {
            apps = newApps
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppVH {
            return AppVH(LayoutInflater.from(parent.context).inflate(R.layout.item_app, parent, false))
        }

        override fun getItemCount() = apps.size

        override fun onBindViewHolder(holder: AppVH, position: Int) {
            val app = apps[position]
            val pm = packageManager
            holder.name.text = app.label
            holder.icon.setImageDrawable(pm.getApplicationIcon(app.pkg))

            val color = glowColor(pm.getApplicationIcon(app.pkg))
            holder.itemView.setOnFocusChangeListener { _, focused -> applyFocus(holder, focused, color) }
            holder.itemView.setOnClickListener { openApp(app.pkg) }
            holder.itemView.setOnLongClickListener {
                showAppOptions(app.pkg)
                true
            }
        }

        inner class AppVH(v: View) : RecyclerView.ViewHolder(v) {
            val icon: ImageView = v.findViewById(R.id.icon)
            val name: TextView = v.findViewById(R.id.name)
        }
    }
}
