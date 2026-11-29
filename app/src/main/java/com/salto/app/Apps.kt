package com.salto.app

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process
import org.json.JSONArray
import org.json.JSONObject
import android.content.Intent
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

@Immutable
data class AppItem(val label: String, val pkg: String, val icon: ImageBitmap)

fun loadApps(ctx: Context): List<AppItem> {
    val pm = ctx.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, 0)
        .filter { it.activityInfo.packageName != ctx.packageName }
        .distinctBy { it.activityInfo.packageName }
        .map {
            AppItem(
                it.loadLabel(pm).toString(),
                it.activityInfo.packageName,
                it.loadIcon(pm).toBitmap(144, 144).asImageBitmap()
            )
        }
        .sortedBy { it.label.lowercase() }
}

fun launch(ctx: Context, pkg: String): Boolean {
    val i = ctx.packageManager.getLaunchIntentForPackage(pkg) ?: return false
    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return try { ctx.startActivity(i); true } catch (e: Exception) { false }
}

class Store(ctx: Context) {
    val p = ctx.getSharedPreferences("salto", Context.MODE_PRIVATE)
    private fun read(k: String) = p.getString(k, "")!!.split(",").filter { it.isNotBlank() }
    fun want() = p.getBoolean("want", false)
    fun setWant(v: Boolean) = p.edit().putBoolean("want", v).apply()
    fun size() = p.getInt("size", 56)
    fun setSize(v: Int) = p.edit().putInt("size", v).apply()
    fun alpha() = p.getInt("alpha", 100)
    fun setAlpha(v: Int) = p.edit().putInt("alpha", v).apply()
    fun colorIdx() = p.getInt("color", 14)
    fun setColor(v: Int) = p.edit().putInt("color", v).apply()
    fun edge() = p.getBoolean("edge", false)
    fun setEdge(v: Boolean) = p.edit().putBoolean("edge", v).apply()
    fun ringIdx() = p.getInt("ring", 0)
    fun setRing(v: Int) = p.edit().putInt("ring", v).apply()
    fun ringWidth() = p.getInt("ringw", 3)
    fun setRingWidth(v: Int) = p.edit().putInt("ringw", v).apply()

    fun exportJson(): String = JSONObject().apply {
        put("app", "SaltaPetalos"); put("version", 1)
        put("favs", JSONArray(favs()))
        put("size", size()); put("alpha", alpha()); put("color", colorIdx())
        put("edge", edge()); put("ring", ringIdx()); put("ringw", ringWidth())
    }.toString(2)

    fun importJson(text: String): Boolean = try {
        val o = JSONObject(text)
        if (o.optString("app") !in listOf("Salto", "SaltaPetalos")) throw IllegalArgumentException()
        o.optJSONArray("favs")?.let { a -> saveFavs(List(a.length()) { a.getString(it) }) }
        if (o.has("size")) setSize(o.getInt("size").coerceIn(56, 88))
        if (o.has("alpha")) setAlpha(o.getInt("alpha").coerceIn(35, 100))
        if (o.has("color")) setColor(o.getInt("color").coerceIn(0, Palette.starts.lastIndex))
        if (o.has("edge")) setEdge(o.getBoolean("edge"))
        if (o.has("ring")) setRing(o.getInt("ring").coerceIn(0, Palette.rings.lastIndex))
        if (o.has("ringw")) setRingWidth(o.getInt("ringw").coerceIn(0, 6))
        true
    } catch (e: Exception) { false }

    fun bubble() = p.getBoolean("bubble", false)
    fun setBubble(v: Boolean) = p.edit().putBoolean("bubble", v).apply()
    fun favs() = read("favs")
    fun recents() = read("recents")
    fun saveFavs(l: List<String>) = p.edit().putString("favs", l.joinToString(",")).apply()
    fun saveRecents(l: List<String>) = p.edit().putString("recents", l.joinToString(",")).apply()
}

object Palette {
    val names = listOf("Pino", "Océano", "Violeta", "Coral", "Ámbar", "Grafito", "Rosa", "Turquesa", "Lima", "Naranja", "Rojo", "Índigo", "Menta", "Negro", "Obsidiana")
    val starts = intArrayOf(0xFF2FA68C.toInt(), 0xFF3B82F6.toInt(), 0xFFA78BFA.toInt(), 0xFFFB7185.toInt(), 0xFFFBBF24.toInt(), 0xFF64748B.toInt(), 0xFFF472B6.toInt(), 0xFF22D3EE.toInt(), 0xFFA3E635.toInt(), 0xFFFB923C.toInt(), 0xFFEF4444.toInt(), 0xFF818CF8.toInt(), 0xFF6EE7B7.toInt(), 0xFF3F3F46.toInt(), 0xFF1A1A22.toInt())
    val ends = intArrayOf(0xFF0F3A31.toInt(), 0xFF1E3A8A.toInt(), 0xFF4C1D95.toInt(), 0xFF9F1239.toInt(), 0xFF92400E.toInt(), 0xFF0F172A.toInt(), 0xFF9D174D.toInt(), 0xFF0E7490.toInt(), 0xFF3F6212.toInt(), 0xFF9A3412.toInt(), 0xFF7F1D1D.toInt(), 0xFF312E81.toInt(), 0xFF065F46.toInt(), 0xFF09090B.toInt(), 0xFF000000.toInt())
    val ringNames = listOf("Blanco", "Negro", "Ámbar", "Pino", "Celeste", "Violeta", "Rosa", "Coral", "Lima", "Rojo")
    val rings = intArrayOf(0xFFFFFFFF.toInt(), 0xFF111111.toInt(), 0xFFF2B84B.toInt(), 0xFF2FA68C.toInt(), 0xFF38BDF8.toInt(), 0xFFA78BFA.toInt(), 0xFFF472B6.toInt(), 0xFFFB7185.toInt(), 0xFFA3E635.toInt(), 0xFFEF4444.toInt())
}

@Suppress("DEPRECATION")
fun hasUsage(c: Context): Boolean {
    val ops = c.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
    return ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.packageName) ==
        AppOpsManager.MODE_ALLOWED
}

@Suppress("DEPRECATION")
fun foregroundPkg(c: Context): String? {
    if (!hasUsage(c)) return null
    val um = c.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
    val now = System.currentTimeMillis()
    val ev = um.queryEvents(now - 2 * 3600_000L, now)
    val e = UsageEvents.Event()
    var last: String? = null
    while (ev.hasNextEvent()) {
        ev.getNextEvent(e)
        if (e.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND &&
            e.packageName != c.packageName && e.packageName != "com.android.systemui"
        ) last = e.packageName
    }
    return last
}

/** Estado real de la burbuja: vive en memoria, así que se reinicia solo si el sistema mata la app. */
val bubbleRunning = mutableStateOf(false)
