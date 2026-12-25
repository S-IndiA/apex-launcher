package com.apex.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.MediaStore
import android.provider.Telephony
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.apex.launcher.model.AppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppLoader(private val context: Context) {

    private val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    private val userManager = context.getSystemService(Context.USER_SERVICE) as UserManager
    private val packageManager = context.packageManager
    private val myUser = Process.myUserHandle()

    private val iconCache = object : LruCache<String, ImageBitmap>(180) {}
    val iconPackManager = IconPackManager(context)
    private var appChangeCallback: LauncherApps.Callback? = null

    fun invalidateIconCache() {
        iconCache.evictAll()
        iconPackManager.clearCache()
    }

    suspend fun loadApps(
        customCategoryOverrides: Map<String, String> = emptyMap(),
        selectedIconPack: String = "",
        circularMask: Boolean = true,
        perAppIconOverrides: Map<String, String> = emptyMap(),
    ): List<AppInfo> =
        withContext(Dispatchers.IO) {
            val profiles = try {
                userManager.userProfiles
            } catch (_: Exception) {
                listOf(myUser)
            }

            val loaded = mutableListOf<AppInfo>()
            val appInfoMap = mutableMapOf<String, ApplicationInfo>()

            for (profile in profiles) {
                val serial = userManager.getSerialNumberForUser(profile)
                val isWork = profile != myUser
                val isQuiet = if (isWork) {
                    try {
                        userManager.isQuietModeEnabled(profile)
                    } catch (_: Exception) {
                        false
                    }
                } else {
                    false
                }

                val activities: List<LauncherActivityInfo> = try {
                    launcherApps.getActivityList(null, profile)
                } catch (_: Exception) {
                    emptyList()
                }

                for (info in activities) {
                    val pkg = info.applicationInfo.packageName
                    // Hide Apex Launcher itself from its own drawer
                    if (pkg == context.packageName) continue
                    val act = info.componentName.className
                    val label = info.label?.toString()?.ifBlank { pkg } ?: pkg
                    appInfoMap[pkg] = info.applicationInfo
                    val key = "$pkg/$act#$serial"

                    // Pre-warm icon bitmap cache (stock or icon pack, optional circular mask)
                    if (iconCache.get(key) == null) {
                        try {
                            val stock = info.getBadgedIcon(0)
                            val overrideSpec = perAppIconOverrides[key]
                            val resolvedDrawable = when {
                                !overrideSpec.isNullOrBlank() && overrideSpec.contains("|") -> {
                                    val (pPkg, dName) = overrideSpec.split("|", limit = 2)
                                    iconPackManager.loadDrawableByName(pPkg, dName) ?: stock
                                }
                                selectedIconPack.isNotBlank() -> {
                                    iconPackManager.resolveIcon(selectedIconPack, pkg, act, stock, 144)
                                }
                                else -> stock
                            }
                            val bmp = drawableToBitmap(resolvedDrawable, 144, circularMask)
                            iconCache.put(key, bmp.asImageBitmap())
                        } catch (_: Exception) {
                            // Ignore individual icon failure
                        }
                    }

                    loaded.add(
                        AppInfo(
                            packageName = pkg,
                            activityName = act,
                            label = label,
                            userSerialNumber = serial,
                            isWorkProfile = isWork,
                            isQuiet = isQuiet,
                            iconKey = key,
                            componentKey = key,
                        )
                    )
                }
            }

            val categorized = SmartCategoryEngine.categorizeAll(loaded, appInfoMap, customCategoryOverrides)
            categorized.sortedWith(compareBy<AppInfo> { it.isWorkProfile }.thenBy { it.label.lowercase() })
        }

    fun getCachedIcon(iconKey: String): ImageBitmap? = iconCache.get(iconKey)

    fun loadIconFallback(
        app: AppInfo,
        selectedIconPack: String = "",
        circularMask: Boolean = true,
        perAppIconOverrides: Map<String, String> = emptyMap(),
    ): ImageBitmap? {
        iconCache.get(app.iconKey)?.let { return it }
        return try {
            val handle = userManager.getUserForSerialNumber(app.userSerialNumber) ?: myUser
            val component = ComponentName(app.packageName, app.activityName)
            val intent = Intent().setComponent(component)
            val info = launcherApps.resolveActivity(intent, handle)
            val stock = info?.getBadgedIcon(0) ?: packageManager.getApplicationIcon(app.packageName)
            val overrideSpec = perAppIconOverrides[app.componentKey]
            val resolved = when {
                !overrideSpec.isNullOrBlank() && overrideSpec.contains("|") -> {
                    val (pPkg, dName) = overrideSpec.split("|", limit = 2)
                    iconPackManager.loadDrawableByName(pPkg, dName) ?: stock
                }
                selectedIconPack.isNotBlank() -> {
                    iconPackManager.resolveIcon(selectedIconPack, app.packageName, app.activityName, stock, 144)
                }
                else -> stock
            }
            val bmp = drawableToBitmap(resolved, 144, circularMask).asImageBitmap()
            iconCache.put(app.iconKey, bmp)
            bmp
        } catch (_: Exception) {
            null
        }
    }

    fun launchApp(app: AppInfo): Boolean {
        return try {
            val handle = userManager.getUserForSerialNumber(app.userSerialNumber) ?: myUser
            val component = ComponentName(app.packageName, app.activityName)
            launcherApps.startMainActivity(component, handle, null, null)
            true
        } catch (_: Exception) {
            try {
                val intent = packageManager.getLaunchIntentForPackage(app.packageName)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (intent != null) {
                    context.startActivity(intent)
                    true
                } else {
                    false
                }
            } catch (_: Exception) {
                false
            }
        }
    }

    fun hasWorkProfile(): Boolean {
        return try {
            userManager.userProfiles.any { it != myUser }
        } catch (_: Exception) {
            false
        }
    }

    fun isWorkProfileQuiet(): Boolean {
        val workUser = getWorkProfileUser() ?: return false
        return try {
            userManager.isQuietModeEnabled(workUser)
        } catch (_: Exception) {
            false
        }
    }

    fun setWorkProfileQuiet(quiet: Boolean): Boolean {
        val workUser = getWorkProfileUser() ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                userManager.requestQuietModeEnabled(quiet, workUser)
            } catch (_: Exception) {
                false
            }
        } else {
            false
        }
    }

    private fun getWorkProfileUser(): UserHandle? {
        return try {
            userManager.userProfiles.firstOrNull { it != myUser }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Auto-detect default dock apps on first launch:
     * Phone (Dialer), Messages, Photos/Gallery, Maps, Camera.
     */
    fun detectDefaultDockApps(allApps: List<AppInfo>): List<AppInfo?> {
        val personal = allApps.filter { !it.isWorkProfile }
        val pool = if (personal.isNotEmpty()) personal else allApps
        val used = mutableSetOf<String>()

        fun pickByIntent(intent: Intent): AppInfo? {
            val resolved = try {
                packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
                    ?.activityInfo?.packageName
            } catch (_: Exception) {
                null
            }
            if (resolved != null) {
                val match = pool.firstOrNull { it.packageName == resolved && it.componentKey !in used }
                if (match != null) {
                    used.add(match.componentKey)
                    return match
                }
            }
            return null
        }

        fun pickByKeywords(keywords: List<String>): AppInfo? {
            val match = pool.firstOrNull { app ->
                app.componentKey !in used && keywords.any { kw ->
                    app.packageName.lowercase().contains(kw) || app.label.lowercase().contains(kw)
                }
            }
            if (match != null) used.add(match.componentKey)
            return match
        }

        val phone = pickByIntent(Intent(Intent.ACTION_DIAL))
            ?: pickByKeywords(listOf("dialer", "phone", "telecom"))

        val messages = pickByIntent(
            Intent(Intent.ACTION_SENDTO).apply {
                val defaultSms = Telephony.Sms.getDefaultSmsPackage(context)
                if (defaultSms != null) `package` = defaultSms
            }
        ) ?: pickByKeywords(listOf("messaging", "messages", "mms", "sms"))

        val photos = pickByKeywords(listOf("apps.photos", "gallery", "photos", "camera.gallery"))

        val maps = pickByKeywords(listOf("apps.maps", "maps", "navigation", "waze"))

        val camera = pickByIntent(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
            ?: pickByKeywords(listOf("camera", "cam"))

        val slots = mutableListOf(phone, messages, photos, maps, camera)
        // Fill any missing slots gracefully with remaining apps
        for (i in slots.indices) {
            if (slots[i] == null) {
                val fallback = pool.firstOrNull { it.componentKey !in used }
                if (fallback != null) {
                    used.add(fallback.componentKey)
                    slots[i] = fallback
                }
            }
        }
        return slots
    }

    fun registerCallback(onChanged: () -> Unit) {
        unregisterCallback()
        val cb = object : LauncherApps.Callback() {
            override fun onPackageRemoved(packageName: String?, user: UserHandle?) {
                clearCacheForPackage(packageName)
                onChanged()
            }

            override fun onPackageAdded(packageName: String?, user: UserHandle?) {
                clearCacheForPackage(packageName)
                onChanged()
            }

            override fun onPackageChanged(packageName: String?, user: UserHandle?) {
                clearCacheForPackage(packageName)
                onChanged()
            }

            override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
                packageNames?.forEach { clearCacheForPackage(it) }
                onChanged()
            }

            override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
                packageNames?.forEach { clearCacheForPackage(it) }
                onChanged()
            }

            override fun onPackagesSuspended(packageNames: Array<out String>?, user: UserHandle?) {
                onChanged()
            }

            override fun onPackagesUnsuspended(packageNames: Array<out String>?, user: UserHandle?) {
                onChanged()
            }
        }
        appChangeCallback = cb
        try {
            launcherApps.registerCallback(cb, Handler(Looper.getMainLooper()))
        } catch (_: Exception) {
            // Ignore if unavailable
        }
    }

    fun unregisterCallback() {
        appChangeCallback?.let {
            try {
                launcherApps.unregisterCallback(it)
            } catch (_: Exception) {
            }
        }
        appChangeCallback = null
    }

    private fun clearCacheForPackage(packageName: String?) {
        if (packageName == null) return
        val snapshot = iconCache.snapshot().keys.toList()
        snapshot.filter { it.startsWith("$packageName/") }.forEach { iconCache.remove(it) }
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int, circularMask: Boolean): Bitmap {
        val raw = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val rawCanvas = Canvas(raw)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable) {
            val inset = -(sizePx * 0.14f).toInt()
            drawable.setBounds(inset, inset, sizePx - inset, sizePx - inset)
        } else {
            drawable.setBounds(0, 0, sizePx, sizePx)
        }
        drawable.draw(rawCanvas)

        if (!circularMask) return raw

        val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
        canvas.drawOval(rect, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(raw, 0f, 0f, paint)
        raw.recycle()
        return output
    }
}
