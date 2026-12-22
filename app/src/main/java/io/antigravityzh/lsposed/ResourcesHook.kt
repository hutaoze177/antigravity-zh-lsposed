package io.antigravityzh.lsposed

import android.content.res.Resources
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

internal object ResourcesHook {
    private const val TAG = "[AntigravityZh][ResHook]"
    private const val TARGET_PACKAGE = "com.google.android.apps.antigravity"

    // Thread-local re-entrancy guard prevents infinite recursion when resolving entry names
    private val inHook = object : ThreadLocal<Boolean>() {
        override fun initialValue(): Boolean = false
    }

    // Cache resolved (resId -> translated template or sentinel) to keep lookup O(1)
    private const val MISS_SENTINEL = "\u0000__MISS__"
    private val idCache = ConcurrentHashMap<Int, String>(2048)

    fun install() {
        val translations = LocaleStore.getTranslations()
        if (translations.isEmpty()) {
            XposedBridge.log("$TAG dictionary is empty, skipping Resources hooks")
            return
        }

        hookGetText(translations)
        hookGetStringNoArgs(translations)
        hookGetStringWithArgs(translations)
        XposedBridge.log("$TAG Resources hooks installed (${translations.size} entries ready)")
    }

    private fun resolveTranslation(res: Resources, resId: Int, translations: Map<String, String>): String? {
        // Fast path: only touch app-package resources (0x7f......), never Android framework (0x01......)
        if ((resId ushr 24) != 0x7f) return null

        val cached = idCache[resId]
        if (cached != null) {
            return if (cached == MISS_SENTINEL) null else cached
        }

        val resolved: String? = try {
            val pkg = res.getResourcePackageName(resId)
            if (pkg != TARGET_PACKAGE) {
                null
            } else {
                val type = res.getResourceTypeName(resId)
                if (type != "string") {
                    null
                } else {
                    val entryName = res.getResourceEntryName(resId)
                    translations[entryName]
                }
            }
        } catch (_: Throwable) {
            null
        }

        idCache[resId] = resolved ?: MISS_SENTINEL
        return resolved
    }

    private fun hookGetText(translations: Map<String, String>) {
        try {
            XposedHelpers.findAndHookMethod(
                Resources::class.java,
                "getText",
                Int::class.javaPrimitiveType,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        if (inHook.get() == true) return
                        inHook.set(true)
                        try {
                            val res = param.thisObject as? Resources ?: return
                            val resId = param.args[0] as? Int ?: return
                            val translated = resolveTranslation(res, resId, translations) ?: return
                            param.result = translated
                        } catch (_: Throwable) {
                            // Fail-open: preserve original English string
                        } finally {
                            inHook.set(false)
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log("$TAG failed to hook Resources.getText(int): ${t.message}")
        }
    }

    private fun hookGetStringNoArgs(translations: Map<String, String>) {
        try {
            XposedHelpers.findAndHookMethod(
                Resources::class.java,
                "getString",
                Int::class.javaPrimitiveType,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        if (inHook.get() == true) return
                        inHook.set(true)
                        try {
                            val res = param.thisObject as? Resources ?: return
                            val resId = param.args[0] as? Int ?: return
                            val translated = resolveTranslation(res, resId, translations) ?: return
                            param.result = translated
                        } catch (_: Throwable) {
                            // Fail-open
                        } finally {
                            inHook.set(false)
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log("$TAG failed to hook Resources.getString(int): ${t.message}")
        }
    }

    private fun hookGetStringWithArgs(translations: Map<String, String>) {
        try {
            XposedHelpers.findAndHookMethod(
                Resources::class.java,
                "getString",
                Int::class.javaPrimitiveType,
                Array<Any>::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        if (inHook.get() == true) return
                        inHook.set(true)
                        try {
                            val res = param.thisObject as? Resources ?: return
                            val resId = param.args[0] as? Int ?: return
                            @Suppress("UNCHECKED_CAST")
                            val formatArgs = param.args[1] as? Array<Any?> ?: return
                            val template = resolveTranslation(res, resId, translations) ?: return
                            // Format safely; on any IllegalFormatException keep original result
                            val formatted = String.format(Locale.getDefault(), template, *formatArgs)
                            param.result = formatted
                        } catch (_: Throwable) {
                            // Fail-open: never crash host app due to format specifier mismatch
                        } finally {
                            inHook.set(false)
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log("$TAG failed to hook Resources.getString(int, Object...): ${t.message}")
        }
    }
}
