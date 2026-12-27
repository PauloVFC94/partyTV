package com.festa.tv

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.util.Base64
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebView
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import fi.iki.elonen.NanoHTTPD
import fi.iki.elonen.NanoWSD
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.concurrent.ConcurrentHashMap

class MainActivity : Activity() {
  private lateinit var web: WebView
  private val players = ConcurrentHashMap<String, NanoWSD.WebSocket>()

  private val server = object : NanoWSD(8080) {
    override fun openWebSocket(h: NanoHTTPD.IHTTPSession) = Player(h)
    override fun serveHttp(s: NanoHTTPD.IHTTPSession): NanoHTTPD.Response =
      NanoHTTPD.newChunkedResponse(NanoHTTPD.Response.Status.OK, "text/html; charset=utf-8", assets.open("phone.html"))
  }

  inner class Player(h: NanoHTTPD.IHTTPSession) : NanoWSD.WebSocket(h) {
    private val id = h.parameters["id"]?.firstOrNull() ?: ""
    override fun onOpen() { players[id] = this }
    override fun onMessage(m: NanoWSD.WebSocketFrame) {
      val js = "onMsg(${JSONObject.quote(id)},${JSONObject.quote(m.textPayload)})"
      runOnUiThread { web.evaluateJavascript(js, null) }
    }
    override fun onClose(c: NanoWSD.WebSocketFrame.CloseCode?, r: String?, remote: Boolean) { players.remove(id, this) }
    override fun onPong(p: NanoWSD.WebSocketFrame?) {}
    override fun onException(e: IOException?) { players.remove(id, this) }
  }

  inner class Bridge {
    @JavascriptInterface fun send(id: String, msg: String) {
      try { players[id]?.send(msg) } catch (e: IOException) { players.remove(id) }
    }
    @JavascriptInterface fun url(): String {
      val ip = NetworkInterface.getNetworkInterfaces().toList().filter { it.isUp }
        .flatMap { it.inetAddresses.toList() }
        .firstOrNull { it is Inet4Address && it.isSiteLocalAddress }?.hostAddress
      return if (ip == null) "" else "http://$ip:8080"
    }
    @JavascriptInterface fun qr(text: String): String {
      val m = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 320, 320)
      val b = Bitmap.createBitmap(320, 320, Bitmap.Config.RGB_565)
      for (x in 0 until 320) for (y in 0 until 320) b.setPixel(x, y, if (m[x, y]) Color.BLACK else Color.WHITE)
      val o = ByteArrayOutputStream(); b.compress(Bitmap.CompressFormat.PNG, 100, o)
      return "data:image/png;base64," + Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP)
    }
  }

  override fun onCreate(state: Bundle?) {
    super.onCreate(state)
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    server.start(0)
    web = WebView(this)
    web.settings.javaScriptEnabled = true
    web.settings.mediaPlaybackRequiresUserGesture = false
    web.addJavascriptInterface(Bridge(), "Android")
    setContentView(web)
    web.loadUrl("file:///android_asset/tv.html")
    web.requestFocus()
  }
  override fun onDestroy() { server.stop(); super.onDestroy() }
}
