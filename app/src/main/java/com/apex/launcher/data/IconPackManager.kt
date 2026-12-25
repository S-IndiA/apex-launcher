package com.apex.launcher.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.Xml
import com.apex.launcher.model.IconPackInfo
import org.xmlpull.v1.XmlPullParser

/**
 * Discovers installed third-party Play Store icon packs and parses their
 * `appfilter.xml` (including `<iconback>`, `<iconmask>`, `<iconupon>`, `<scale>`).
 */
class IconPackManager(private val context: Context) {

    private val pm = context.packageManager

    private val themeActions = listOf(
        "org.adw.launcher.THEMES",
        "com.gau.go.launcherex.theme",
        "com.novalauncher.THEME",
        "com.anddoes.launcher.THEME",
    )

    private data class LoadedPack(
        val packageName: String,
        val resources: Resources,
        val componentMap: Map<String, String>,
        val iconBacks: List<String>,
        val iconMask: String?,
        val iconUpon: String?,
        val scale: Float,
    )

    private val loadedPacks = mutableMapOf<String, LoadedPack>()

    fun discoverIconPacks(): List<IconPackInfo> {
        val seen = linkedMapOf<String, IconPackInfo>()
        for (action in themeActions) {
            val intent = Intent(action)
            val resolved = try {
                pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            } catch (_: Exception) {
                emptyList()
            }
            for (ri in resolved) {
                val pkg = ri.activityInfo?.packageName ?: continue
                if (pkg == context.packageName || pkg in seen) continue
                val label = ri.loadLabel(pm)?.toString()?.ifBlank { pkg } ?: pkg
                seen[pkg] = IconPackInfo(packageName = pkg, label = label)
            }
        }
        return seen.values.sortedBy { it.label.lowercase() }
    }

    fun clearCache() {
        loadedPacks.clear()
    }

    private fun getOrLoadPack(packPackage: String): LoadedPack? {
        if (packPackage.isBlank()) return null
        loadedPacks[packPackage]?.let { return it }
        return try {
            val res = pm.getResourcesForApplication(packPackage)
            val componentMap = mutableMapOf<String, String>()
            val iconBacks = mutableListOf<String>()
            var iconMask: String? = null
            var iconUpon: String? = null
            var scale = 1.0f

            val parser: XmlPullParser? = run {
                val xmlId = res.getIdentifier("appfilter", "xml", packPackage)
                if (xmlId != 0) {
                    res.getXml(xmlId)
                } else {
                    try {
                        val stream = res.assets.open("appfilter.xml")
                        Xml.newPullParser().apply { setInput(stream, "UTF-8") }
                    } catch (_: Exception) {
                        null
                    }
                }
            }

            if (parser != null) {
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG) {
                        when (parser.name) {
                            "item" -> {
                                val comp = parser.getAttributeValue(null, "component")
                                val drawable = parser.getAttributeValue(null, "drawable")
                                if (!comp.isNullOrBlank() && !drawable.isNullOrBlank()) {
                                    componentMap[comp] = drawable
                                }
                            }
                            "iconback" -> {
                                for (i in 0 until parser.attributeCount) {
                                    val name = parser.getAttributeName(i)
                                    val value = parser.getAttributeValue(i)
                                    if (name.startsWith("img") && !value.isNullOrBlank()) {
                                        iconBacks.add(value)
                                    }
                                }
                            }
                            "iconmask" -> {
                                iconMask = parser.getAttributeValue(null, "img1")
                            }
                            "iconupon" -> {
                                iconUpon = parser.getAttributeValue(null, "img1")
                            }
                            "scale" -> {
                                scale = parser.getAttributeValue(null, "factor")?.toFloatOrNull() ?: 1.0f
                            }
                        }
                    }
                    event = parser.next()
                }
            }

            LoadedPack(
                packageName = packPackage,
                resources = res,
                componentMap = componentMap,
                iconBacks = iconBacks,
                iconMask = iconMask,
                iconUpon = iconUpon,
                scale = scale.coerceIn(0.4f, 1.2f),
            ).also { loadedPacks[packPackage] = it }
        } catch (_: Exception) {
            null
        }
    }

    fun loadDrawableByName(packPackage: String, drawableName: String): Drawable? {
        val pack = getOrLoadPack(packPackage) ?: return null
        return loadPackDrawable(pack, drawableName)
    }

    fun getPackDrawableNames(packPackage: String, limit: Int = 120): List<String> {
        val pack = getOrLoadPack(packPackage) ?: return emptyList()
        return pack.componentMap.values.distinct().sorted().take(limit)
    }

    /**
     * Resolves an icon for `packageName/activityName` from `packPackage`.
     * Falls back to `<iconback>`, `<iconmask>`, `<iconupon>`, and `<scale>` compositing if unthemed.
     */
    fun resolveIcon(
        packPackage: String,
        packageName: String,
        activityName: String,
        stockFallback: Drawable,
        sizePx: Int = 144,
    ): Drawable {
        val pack = getOrLoadPack(packPackage) ?: return stockFallback
        val key = "ComponentInfo{$packageName/$activityName}"
        val matched = pack.componentMap[key]
        if (matched != null) {
            loadPackDrawable(pack, matched)?.let { return it }
        }

        // Unthemed fallback compositing
        if (pack.iconBacks.isEmpty() && pack.iconMask == null && pack.iconUpon == null && pack.scale == 1.0f) {
            return stockFallback
        }

        return try {
            val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

            // Draw random-deterministic iconback
            if (pack.iconBacks.isNotEmpty()) {
                val backName = pack.iconBacks[Math.abs(packageName.hashCode()) % pack.iconBacks.size]
                loadPackDrawable(pack, backName)?.let { back ->
                    back.setBounds(0, 0, sizePx, sizePx)
                    back.draw(canvas)
                }
            }

            // Draw scaled stock icon
            val scaledSize = (sizePx * pack.scale).toInt()
            val inset = (sizePx - scaledSize) / 2
            val temp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val tempCanvas = Canvas(temp)
            stockFallback.setBounds(inset, inset, inset + scaledSize, inset + scaledSize)
            stockFallback.draw(tempCanvas)

            // Apply iconmask if present
            if (pack.iconMask != null) {
                loadPackDrawable(pack, pack.iconMask)?.let { mask ->
                    val maskBmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                    val mc = Canvas(maskBmp)
                    mask.setBounds(0, 0, sizePx, sizePx)
                    mask.draw(mc)
                    paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
                    tempCanvas.drawBitmap(maskBmp, 0f, 0f, paint)
                    paint.xfermode = null
                    maskBmp.recycle()
                }
            }

            canvas.drawBitmap(temp, 0f, 0f, paint)
            temp.recycle()

            // Draw iconupon overlay
            if (pack.iconUpon != null) {
                loadPackDrawable(pack, pack.iconUpon)?.let { upon ->
                    upon.setBounds(0, 0, sizePx, sizePx)
                    upon.draw(canvas)
                }
            }

            BitmapDrawable(context.resources, out)
        } catch (_: Exception) {
            stockFallback
        }
    }

    @Suppress("DEPRECATION")
    private fun loadPackDrawable(pack: LoadedPack, name: String): Drawable? {
        return try {
            val id = pack.resources.getIdentifier(name, "drawable", pack.packageName)
            if (id != 0) pack.resources.getDrawable(id, null) else null
        } catch (_: Exception) {
            null
        }
    }
}
