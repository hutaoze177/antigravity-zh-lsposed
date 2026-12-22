package io.antigravityzh.lsposed

import de.robv.android.xposed.XposedBridge
import org.json.JSONObject
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.zip.ZipFile

internal object LocaleStore {
    private const val TAG = "[AntigravityZh]"
    private const val ASSET_ENTRY = "assets/locale_zh.json"
    private const val PLUGIN_DESC_ASSET_ENTRY = "assets/plugin_descriptions_zh.json"
    const val EXTERNAL_OVERRIDE_PATH = "/sdcard/Android/media/com.google.android.apps.antigravity/locale_zh.json"
    const val EXTERNAL_PLUGIN_DESC_PATH = "/sdcard/Android/media/com.google.android.apps.antigravity/plugin_descriptions_zh.json"

    @Volatile
    var moduleApkPath: String? = null

    @Volatile
    private var cachedMap: Map<String, String>? = null

    @Volatile
    private var cachedPluginDescMap: Map<String, String>? = null

    fun getPluginDescriptions(): Map<String, String> {
        cachedPluginDescMap?.let { return it }
        return synchronized(this) {
            cachedPluginDescMap?.let { return@synchronized it }
            val merged = HashMap<String, String>(128)
            val apkPath = moduleApkPath
            if (!apkPath.isNullOrBlank()) {
                try {
                    ZipFile(apkPath).use { zip ->
                        val entry = zip.getEntry(PLUGIN_DESC_ASSET_ENTRY)
                        if (entry != null) {
                            val raw = zip.getInputStream(entry).bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
                            parseJsonInto(raw, merged)
                            XposedBridge.log("$TAG loaded bundled $PLUGIN_DESC_ASSET_ENTRY (${merged.size} entries)")
                        }
                    }
                } catch (t: Throwable) {
                    XposedBridge.log("$TAG failed to load plugin descriptions: ${t.message}")
                }
            }
            try {
                val extFile = File(EXTERNAL_PLUGIN_DESC_PATH)
                if (extFile.exists() && extFile.isFile && extFile.canRead()) {
                    val raw = extFile.readText(StandardCharsets.UTF_8)
                    val applied = parseJsonInto(raw, merged)
                    XposedBridge.log("$TAG loaded external plugin descriptions ($applied entries, total=${merged.size})")
                }
            } catch (t: Throwable) {
                XposedBridge.log("$TAG skipped external plugin descriptions: ${t.message}")
            }
            val immutable = merged.toMap()
            cachedPluginDescMap = immutable
            immutable
        }
    }

    fun getTranslations(): Map<String, String> {
        cachedMap?.let { return it }
        return synchronized(this) {
            cachedMap?.let { return@synchronized it }
            val merged = HashMap<String, String>(2048)

            // 1. Load bundled zh-CN dictionary from module APK assets
            val apkPath = moduleApkPath
            if (!apkPath.isNullOrBlank()) {
                try {
                    ZipFile(apkPath).use { zip ->
                        val entry = zip.getEntry(ASSET_ENTRY)
                        if (entry != null) {
                            val raw = zip.getInputStream(entry).bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
                            parseJsonInto(raw, merged)
                            XposedBridge.log("$TAG loaded bundled $ASSET_ENTRY (${merged.size} entries)")
                        } else {
                            XposedBridge.log("$TAG missing $ASSET_ENTRY in module APK")
                        }
                    }
                } catch (t: Throwable) {
                    XposedBridge.log("$TAG failed to load bundled dictionary: ${t.message}")
                }
            }

            // 2. Optional external read-only override file for user customization
            try {
                val extFile = File(EXTERNAL_OVERRIDE_PATH)
                if (extFile.exists() && extFile.isFile && extFile.canRead()) {
                    val before = merged.size
                    val raw = extFile.readText(StandardCharsets.UTF_8)
                    val applied = parseJsonInto(raw, merged)
                    XposedBridge.log("$TAG loaded external override ($applied entries, total=${merged.size}, prev=$before)")
                }
            } catch (t: Throwable) {
                XposedBridge.log("$TAG skipped external override: ${t.message}")
            }

            val immutable = merged.toMap()
            cachedMap = immutable
            immutable
        }
    }

    private fun parseJsonInto(raw: String, target: MutableMap<String, String>): Int {
        if (raw.isBlank()) return 0
        val obj = JSONObject(raw)
        var count = 0
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            if (key.isBlank()) continue
            val value = obj.optString(key, "")
            if (value.isNotEmpty()) {
                target[key] = value
                count++
            }
        }
        return count
    }
}
