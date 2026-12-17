package com.poulx.tools

import android.app.Activity
import android.content.pm.PackageManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import rikka.shizuku.Shizuku

class MainActivity : Activity() {
    private lateinit var web: WebView
    private val requestCode = 7301
    private val permissionListener = Shizuku.OnRequestPermissionResultListener { code, grant ->
        if (code == requestCode) runOnUiThread { toast(if (grant == PackageManager.PERMISSION_GRANTED) "Izin Shizuku diberikan" else "Izin Shizuku ditolak") }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Shizuku.addRequestPermissionResultListener(permissionListener)
        web = WebView(this).apply {
            settings.javaScriptEnabled = true; settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            webViewClient = WebViewClient(); webChromeClient = WebChromeClient()
            addJavascriptInterface(NativeBridge(), "PoulXNative")
        }
        setContentView(web); web.loadUrl("file:///android_asset/index.html")
    }
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
    inner class NativeBridge {
        @JavascriptInterface fun startOverlay() { runOnUiThread {
            if (!Settings.canDrawOverlays(this@MainActivity)) { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))); toast("Izinkan tampil di atas aplikasi lain, lalu tekan tombol overlay lagi.") }
            else { val i=Intent(this@MainActivity,FloatingOverlayService::class.java); if(Build.VERSION.SDK_INT>=26) startForegroundService(i) else startService(i); toast("Overlay PoulXTools aktif") }
        } }
        @JavascriptInterface fun stopOverlay() { runOnUiThread { stopService(Intent(this@MainActivity,FloatingOverlayService::class.java)) } }
        @JavascriptInterface fun openNebula(): Boolean { return try { val i=packageManager.getLaunchIntentForPackage("com.nebula.mouse"); if(i!=null){i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);true}else{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://play.google.com/store/apps/details?id=com.nebula.mouse")));false} } catch(e:Exception){false} }
        @JavascriptInterface fun shizukuStatus(): String = try { if(!Shizuku.pingBinder()) "Shizuku tidak aktif" else if(Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED) "Shizuku aktif dan diizinkan" else "Shizuku aktif, izin belum diberikan" } catch(e:Exception){"Shizuku belum tersedia"}
        @JavascriptInterface fun requestShizuku() { runOnUiThread { try { if(!Shizuku.pingBinder()) toast("Jalankan Shizuku terlebih dahulu") else if(Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED) toast("Izin Shizuku sudah aktif") else Shizuku.requestPermission(requestCode) } catch(e:Exception){toast("Shizuku belum terhubung")} } }
        @JavascriptInterface fun keyboardSettings() { runOnUiThread { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); toast("Aktifkan PoulXTools Keyboard Monitor di Aksesibilitas") } }
    }
    override fun onDestroy(){ Shizuku.removeRequestPermissionResultListener(permissionListener); super.onDestroy() }
    @Deprecated("Deprecated in Android") override fun onBackPressed(){ if(::web.isInitialized && web.canGoBack()) web.goBack() else super.onBackPressed() }
}
