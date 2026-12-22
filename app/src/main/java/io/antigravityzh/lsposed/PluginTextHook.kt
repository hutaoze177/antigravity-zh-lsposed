package io.antigravityzh.lsposed

import android.text.BoringLayout
import android.text.StaticLayout
import android.text.TextPaint
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers

/**
 * Pure presentation-layer localization for cloud-fetched plugin catalog descriptions.
 * Uses exact whole-string matching on Android framework text layout APIs (never touches networking
 * or obfuscated app classes). Forces StaticLayout fallback on matched strings so line wrapping
 * recalculates accurately for Chinese glyphs.
 */
internal object PluginTextHook {
    private const val TAG = "[AntigravityZh][PluginText]"
    private const val MIN_LEN = 12
    private const val MAX_LEN = 360

    fun install() {
        val map = LocaleStore.getPluginDescriptions()
        if (map.isEmpty()) {
            XposedBridge.log("$TAG plugin descriptions map is empty, skipping")
            return
        }

        hookBoringLayoutIsBoring(map)
        hookStaticLayoutObtain(map)
        XposedBridge.log("$TAG plugin description layout hooks installed (${map.size} entries)")
    }

    private fun lookupExact(source: CharSequence?, map: Map<String, String>): String? {
        if (source == null) return null
        val len = source.length
        if (len < MIN_LEN || len > MAX_LEN) return null
        val text = source.toString()
        map[text]?.let { return it }
        val trimmed = text.trim()
        if (trimmed.length != text.length) {
            return map[trimmed]
        }
        return null
    }

    private fun hookBoringLayoutIsBoring(map: Map<String, String>) {
        try {
            XposedBridge.hookAllMethods(
                BoringLayout::class.java,
                "isBoring",
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        try {
                            val source = param.args.firstOrNull() as? CharSequence ?: return
                            if (lookupExact(source, map) != null) {
                                // Return null so Compose falls back to StaticLayout with accurate Chinese metrics
                                param.result = null
                            }
                        } catch (_: Throwable) {
                            // Fail-open
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log("$TAG failed to hook BoringLayout.isBoring: ${t.message}")
        }
    }

    private fun hookStaticLayoutObtain(map: Map<String, String>) {
        try {
            XposedHelpers.findAndHookMethod(
                StaticLayout.Builder::class.java,
                "obtain",
                CharSequence::class.java,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                TextPaint::class.java,
                Int::class.javaPrimitiveType,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        try {
                            val source = param.args[0] as? CharSequence ?: return
                            val start = param.args[1] as? Int ?: return
                            val end = param.args[2] as? Int ?: return
                            // Only replace full-string layout requests to avoid substring index issues
                            if (start != 0 || end != source.length) return
                            val translated = lookupExact(source, map) ?: return
                            param.args[0] = translated
                            param.args[2] = translated.length
                        } catch (_: Throwable) {
                            // Fail-open
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log("$TAG failed to hook StaticLayout.Builder.obtain: ${t.message}")
        }
    }
}
