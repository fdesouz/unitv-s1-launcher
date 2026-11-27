package br.com.unitv.home

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.drawable.Drawable
import android.net.ConnectivityManager
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.KeyEvent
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HomeActivity : AppCompatActivity() {

    private lateinit var rows: RecyclerView
    private lateinit var search: EditText
    private lateinit var clock: TextView
    private lateinit var date: TextView
    private lateinit var network: TextView

    private var installed: List<AppInfo> = emptyList()
    private var config = HomeConfig(null, mutableListOf(), mutableSetOf())
    private var tickRegistered = false

    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val dateFormat = SimpleDateFormat("EEEE, d 'de' MMMM", Locale("pt", "BR"))

    private val tickReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) = updateClock()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)
        rows = findViewById(R.id.rows)
        search = findViewById(R.id.search)
        clock = findViewById(R.id.clock)
        date = findViewById(R.id.date)
        network = findViewById(R.id.network)
        rows.layoutManager = LinearLayoutManager(this)
        rows.setHasFixedSize(false)
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) = refresh()
        })
    }

    override fun onResume() {
        super.onResume()
        registerReceiver(tickReceiver, IntentFilter(Intent.ACTION_TIME_TICK))
        tickRegistered = true
        loadInstalled()
        config = HomePrefs.load(this)
        refresh()
        updateClock()
        updateNetwork()
    }

    override fun onPause() {
        super.onPause()
        if (tickRegistered) {
            unregisterReceiver(tickReceiver)
            tickRegistered = false
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_MENU) {
            openEditor()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (search.text.isNotEmpty()) {
            search.setText("")
        }
    }

    private fun loadInstalled() {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        installed = pm.queryIntentActivities(intent, 0)
            .mapNotNull {
                val pkg = it.activityInfo.packageName
                if (pkg == packageName) null else AppInfo(it.loadLabel(pm).toString(), pkg, it.loadIcon(pm))
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase(Locale.getDefault()) }
    }

    private fun refresh() {
        val query = search.text.toString().trim()
        val byPkg = installed.associateBy { it.packageName }
        fun matches(a: AppInfo) = query.isEmpty() || a.label.contains(query, true)

        val list = mutableListOf<Row>()
        list.add(Row("Atalhos", emptyList(), shortcuts()))

        config.featured?.takeIf { it.isNotEmpty() && query.isEmpty() }?.let { pkg ->
            byPkg[pkg]?.let { list.add(Row("Destaque", listOf(it), emptyList())) }
        }

        val shown = mutableSetOf<String>()
        config.rows.forEach { r ->
            val apps = r.packages.mapNotNull { byPkg[it] }
                .filter { it.packageName !in config.hidden && matches(it) }
            if (apps.isNotEmpty()) {
                list.add(Row(r.title, apps, emptyList()))
                shown.addAll(apps.map { it.packageName })
            }
        }

        val rest = installed.filter { it.packageName !in config.hidden && it.packageName !in shown && matches(it) }
        if (rest.isNotEmpty()) list.add(Row("Todos os aplicativos", rest, emptyList()))

        rows.adapter = RowAdapter(list)
    }

    private fun shortcuts() = listOf(
        Shortcut("Personalizar") { openEditor() },
        Shortcut("Wi-Fi") { openSystem(Settings.ACTION_WIFI_SETTINGS) },
        Shortcut("Bluetooth") { openSystem(Settings.ACTION_BLUETOOTH_SETTINGS) },
        Shortcut("Configurações") { openSystem(Settings.ACTION_SETTINGS) }
    )

    private fun openEditor() = openInternal("br.com.unitv.home.EditActivity", null)

    private fun openInternal(className: String, pkg: String?) {
        try {
            val i = Intent().setClassName(this, className)
            if (pkg != null) i.putExtra("package", pkg)
            startActivity(i)
        } catch (e: Exception) {
            Toast.makeText(this, "Tela de personalização indisponível", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openSystem(action: String) {
        try {
            startActivity(Intent(action))
        } catch (e: Exception) {
            Toast.makeText(this, "Não foi possível abrir", Toast.LENGTH_SHORT).show()
        }
    }

    private fun launch(app: AppInfo) {
        val i = packageManager.getLaunchIntentForPackage(app.packageName)
        if (i == null) {
            Toast.makeText(this, "Não foi possível abrir ${app.label}", Toast.LENGTH_SHORT).show()
            return
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(i)
    }

    private fun showOptions(app: AppInfo) {
        val items = arrayOf("Abrir", "Definir como destaque", "Adicionar/remover de fileira", "Ocultar da Home")
        AlertDialog.Builder(this)
            .setTitle(app.label)
            .setItems(items) { _, which ->
                when (which) {
                    0 -> launch(app)
                    1 -> { config.featured = app.packageName; HomePrefs.save(this, config); refresh() }
                    2 -> openInternal("br.com.unitv.home.RowEditActivity", app.packageName)
                    3 -> { config.hidden.add(app.packageName); HomePrefs.save(this, config); refresh() }
                }
            }
            .show()
    }

    private fun updateClock() {
        val now = Date()
        clock.text = timeFormat.format(now)
        date.text = dateFormat.format(now).replaceFirstChar { it.uppercase(Locale.getDefault()) }
    }

    @Suppress("DEPRECATION")
    private fun updateNetwork() {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val info = cm.activeNetworkInfo
        network.text = when {
            info == null || !info.isConnected -> "Sem internet"
            info.type == ConnectivityManager.TYPE_WIFI -> "Wi-Fi conectado"
            info.type == ConnectivityManager.TYPE_ETHERNET -> "Ethernet conectada"
            else -> "Conectado"
        }
    }

    data class AppInfo(val label: String, val packageName: String, val icon: Drawable)
    data class Shortcut(val label: String, val action: () -> Unit)
    data class Row(val title: String, val apps: List<AppInfo>, val shortcuts: List<Shortcut>)

    inner class RowAdapter(private val data: List<Row>) : RecyclerView.Adapter<RowVH>() {
        override fun onCreateViewHolder(p: ViewGroup, t: Int) =
            RowVH(LayoutInflater.from(p.context).inflate(R.layout.item_row, p, false))
        override fun getItemCount() = data.size
        override fun onBindViewHolder(h: RowVH, i: Int) = h.bind(data[i])
    }

    inner class RowVH(v: View) : RecyclerView.ViewHolder(v) {
        private val title: TextView = v.findViewById(R.id.title)
        private val list: RecyclerView = v.findViewById(R.id.apps)
        fun bind(row: Row) {
            title.text = row.title
            list.layoutManager = LinearLayoutManager(this@HomeActivity, LinearLayoutManager.HORIZONTAL, false)
            list.adapter = if (row.shortcuts.isNotEmpty()) ShortcutAdapter(row.shortcuts) else AppAdapter(row.apps)
        }
    }

    inner class AppAdapter(private val data: List<AppInfo>) : RecyclerView.Adapter<AppVH>() {
        override fun onCreateViewHolder(p: ViewGroup, t: Int) =
            AppVH(LayoutInflater.from(p.context).inflate(R.layout.item_app, p, false))
        override fun getItemCount() = data.size
        override fun onBindViewHolder(h: AppVH, i: Int) = h.bind(data[i])
    }

    inner class AppVH(v: View) : RecyclerView.ViewHolder(v) {
        private val icon: ImageView = v.findViewById(R.id.icon)
        private val name: TextView = v.findViewById(R.id.name)
        fun bind(app: AppInfo) {
            icon.setImageDrawable(app.icon)
            name.text = app.label
            itemView.isFocusable = true
            itemView.isClickable = true
            itemView.isLongClickable = true
            itemView.setOnClickListener { launch(app) }
            itemView.setOnLongClickListener { showOptions(app); true }
        }
    }

    inner class ShortcutAdapter(private val data: List<Shortcut>) : RecyclerView.Adapter<ShortcutVH>() {
        override fun onCreateViewHolder(p: ViewGroup, t: Int) =
            ShortcutVH(LayoutInflater.from(p.context).inflate(R.layout.item_shortcut, p, false))
        override fun getItemCount() = data.size
        override fun onBindViewHolder(h: ShortcutVH, i: Int) = h.bind(data[i])
    }

    inner class ShortcutVH(v: View) : RecyclerView.ViewHolder(v) {
        private val name: TextView = v.findViewById(R.id.name)
        fun bind(s: Shortcut) {
            name.text = s.label
            itemView.isFocusable = true
            itemView.isClickable = true
            itemView.setOnClickListener { s.action() }
        }
    }
}
