package io.antigravityzh.lsposed

import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.IXposedHookZygoteInit
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.callbacks.XC_LoadPackage

class MainHook : IXposedHookZygoteInit, IXposedHookLoadPackage {

    companion object {
        private const val TAG = "[AntigravityZh]"
        private const val TARGET_PACKAGE = "com.google.android.apps.antigravity"
    }

    override fun initZygote(startupParam: IXposedHookZygoteInit.StartupParam) {
        LocaleStore.moduleApkPath = startupParam.modulePath
    }

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (lpparam.packageName != TARGET_PACKAGE) return
        XposedBridge.log("$TAG loaded in ${lpparam.packageName} (${lpparam.processName})")
        try {
            ResourcesHook.install()
        } catch (t: Throwable) {
            XposedBridge.log("$TAG ResourcesHook install failed: ${t.message}")
            XposedBridge.log(t)
        }
        try {
            PluginTextHook.install()
        } catch (t: Throwable) {
            XposedBridge.log("$TAG PluginTextHook install failed: ${t.message}")
            XposedBridge.log(t)
        }
    }
}
