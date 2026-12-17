package com.example.kemasdulu.utils

import com.example.kemasdulu.R
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Outline
import android.graphics.drawable.GradientDrawable
import android.location.Location
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewOutlineProvider
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.TextView
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

class DriverMapView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    companion object {
        const val STORE_LAT = -6.89806
        const val STORE_LNG = 107.63739
        private const val PREF_NAME = "KemasDuluPrefs"
        private const val KEY_ROUTE_KEY = "driver_map_route_key"
        private const val KEY_ROUTE_START_MS = "driver_map_start_ms"
    }

    private var storeLat = STORE_LAT
    private var storeLng = STORE_LNG
    private var destLat = 0.0
    private var destLng = 0.0
    private var destLabel = context.getString(R.string.x_map_dest_default)
    private var distanceKm: Double? = null
    private var estimatedDurationMs: Long = 30 * 60 * 1000L
    private var routeStartMs: Long = System.currentTimeMillis()
    private var courierLabel = context.getString(R.string.x_map_courier)
    private var lastLoadedKey = ""

    private val webView: WebView
    private val tvInfoBadge: TextView
    private val btnOpenGmaps: TextView
    private val uiHandler = Handler(Looper.getMainLooper())
    private val badgeTicker = object : Runnable {
        override fun run() {
            updateBadge()
            uiHandler.postDelayed(this, 10_000L)
        }
    }

    init {
        val cornerRadiusPx = 14f * resources.displayMetrics.density
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setRoundRect(0, 0, view.width, view.height, cornerRadiusPx)
            }
        }
        clipToOutline = true
        setBackgroundColor(Color.parseColor("#EEF4EE"))

        webView = WebView(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
            webViewClient = WebViewClient()
            if (!isInEditMode) {
                setupWebView(this)
            }
        }
        addView(webView)

        val padH = (10 * resources.displayMetrics.density).roundToInt()
        val padV = (6 * resources.displayMetrics.density).roundToInt()
        val margin = (10 * resources.displayMetrics.density).roundToInt()

        tvInfoBadge = TextView(context).apply {
            textSize = 11.5f
            setTextColor(Color.parseColor("#1B3B1E"))
            setPadding(padH, padV, padH, padV)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F2FFFFFF"))
                cornerRadius = 18f * resources.displayMetrics.density
                setStroke(
                    (1 * resources.displayMetrics.density).roundToInt(),
                    Color.parseColor("#CBD9CC")
                )
            }
            layoutParams = LayoutParams(
                LayoutParams.WRAP_CONTENT,
                LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.START
            ).apply {
                setMargins(margin, margin, margin, margin)
            }
        }
        addView(tvInfoBadge)

        btnOpenGmaps = TextView(context).apply {
            text = context.getString(R.string.x_map_open)
            textSize = 11.5f
            setTextColor(Color.WHITE)
            setPadding(padH, padV, padH, padV)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#E61B5E20"))
                cornerRadius = 18f * resources.displayMetrics.density
            }
            layoutParams = LayoutParams(
                LayoutParams.WRAP_CONTENT,
                LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM or Gravity.END
            ).apply {
                setMargins(margin, margin, margin, margin)
            }
            setOnClickListener { bukaDiGoogleMaps() }
        }
        addView(btnOpenGmaps)

        if (!isInEditMode) {
            runCatching { muatDataDariProfil() }
        } else {
            tvInfoBadge.text = context.getString(R.string.x_map_preview)
        }
    }

    @SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
    private fun setupWebView(wv: WebView) {
        wv.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            loadsImagesAutomatically = true
        }
        wv.addJavascriptInterface(MapBridge(), "AndroidBridge")
        wv.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE ->
                    v.parent?.requestDisallowInterceptTouchEvent(true)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                    v.parent?.requestDisallowInterceptTouchEvent(false)
            }
            false
        }
    }

    private inner class MapBridge {
        @JavascriptInterface
        fun onRouteDuration(durationSeconds: Double) {
            if (!durationSeconds.isFinite() || durationSeconds <= 0.0) return
            uiHandler.post {
                val faktor = if (isJamSibuk()) 1.35 else 1.15
                estimatedDurationMs = (durationSeconds * 1000.0 * faktor)
                    .toLong()
                    .coerceIn(5 * 60 * 1000L, 120 * 60 * 1000L)
                updateBadge()
            }
        }
    }

    fun muatDataDariProfil() {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val savedAddress = AppPreferences.getProfileAddress(context).trim()
        val savedLat = bacaKoordinat(prefs, AppPreferences.userKey(context, AppPreferences.KEY_PROFILE_LAT))
        val savedLng = bacaKoordinat(prefs, AppPreferences.userKey(context, AppPreferences.KEY_PROFILE_LNG))

        val label = if (savedAddress.isNotEmpty()) ringkasAlamat(savedAddress) else context.getString(R.string.x_map_profile_addr)
        setRouteInfo(
            destAddress = label,
            destLat = savedLat,
            destLng = savedLng,
            storeLat = STORE_LAT,
            storeLng = STORE_LNG
        )
    }

    private fun bacaKoordinat(prefs: SharedPreferences, key: String): Double {
        val raw = prefs.all[key] ?: return 0.0
        return when (raw) {
            is Float -> raw.toDouble()
            is Double -> raw
            is Number -> raw.toDouble()
            is String -> raw.toDoubleOrNull() ?: 0.0
            else -> 0.0
        }.let { if (it.isFinite()) it else 0.0 }
    }

    fun setRouteInfo(
        destAddress: String,
        destLat: Double,
        destLng: Double,
        storeLat: Double = STORE_LAT,
        storeLng: Double = STORE_LNG
    ) {
        this.storeLat = storeLat
        this.storeLng = storeLng
        this.destLat = destLat
        this.destLng = destLng
        this.destLabel = if (destAddress.isNotBlank()) ringkasAlamat(destAddress) else context.getString(R.string.x_map_dest_default)

        this.distanceKm = if (destLat != 0.0 || destLng != 0.0) {
            runCatching {
                val hasil = FloatArray(1)
                Location.distanceBetween(storeLat, storeLng, destLat, destLng, hasil)
                (hasil[0] / 1000.0).takeIf { it.isFinite() }?.coerceAtLeast(0.1)
            }.getOrNull()
        } else {
            null
        }

        val km = distanceKm
        if (km != null) {
            val faktorMenit = if (isJamSibuk()) 4.5 else 3.0
            val estimasiMenit = (km * faktorMenit).roundToInt().coerceIn(5, 90)
            estimatedDurationMs = estimasiMenit * 60_000L
        }

        sinkronkanWaktuMulai("$storeLat,$storeLng->$destLat,$destLng")
        updateBadge()
        muatPetaLeaflet()
    }

    private fun sinkronkanWaktuMulai(routeKey: String) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val prefRouteKey = AppPreferences.userKey(context, KEY_ROUTE_KEY)
        val prefStartKey = AppPreferences.userKey(context, KEY_ROUTE_START_MS)
        val savedKey = prefs.getString(prefRouteKey, null)
        val savedStart = prefs.getLong(prefStartKey, 0L)
        val now = System.currentTimeMillis()
        if (savedKey == routeKey && savedStart > 0L && now >= savedStart) {
            routeStartMs = savedStart
        } else {
            routeStartMs = now
            prefs.edit()
                .putString(prefRouteKey, routeKey)
                .putLong(prefStartKey, routeStartMs)
                .apply()
        }
    }

    fun setCourierLabel(label: String) {
        if (label.isNotBlank() && courierLabel != label) {
            courierLabel = label
            updateBadge()
        }
    }

    fun setCourierName(name: String) {
        setCourierLabel(name)
    }

    fun setProgress(value: Float) {}
    fun startAnimation() {}
    fun stopAnimation() {}

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!isInEditMode) {
            runCatching { muatDataDariProfil() }
            uiHandler.removeCallbacks(badgeTicker)
            uiHandler.post(badgeTicker)
        }
    }

    override fun onDetachedFromWindow() {
        uiHandler.removeCallbacks(badgeTicker)
        super.onDetachedFromWindow()
    }

    private fun isJamSibuk(): Boolean {
        val cal = Calendar.getInstance()
        val totalMenit = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return totalMenit in (7 * 60)..(9 * 60 + 30) ||
                totalMenit in (16 * 60 + 30)..(19 * 60 + 30)
    }

    private fun updateBadge() {
        val km = distanceKm
        if (km == null) {
            tvInfoBadge.text = context.getString(R.string.x_map_gps_unset, courierLabel)
            return
        }
        val kmStr = String.format(Labels.locale(context), "%.1f km", km)
        val elapsed = (System.currentTimeMillis() - routeStartMs).coerceAtLeast(0L)
        val sisaMs = (estimatedDurationMs - elapsed).coerceAtLeast(0L)
        val sisaMenit = (sisaMs / 60_000.0).roundToInt()

        tvInfoBadge.text = if (sisaMs <= 0L) {
            context.getString(R.string.x_map_arrived, kmStr)
        } else {
            val kondisi = context.getString(if (isJamSibuk()) R.string.x_map_heavy else R.string.x_map_smooth)
            context.getString(R.string.x_map_eta, kmStr, sisaMenit.coerceAtLeast(1), kondisi)
        }
    }

    private fun bukaDiGoogleMaps() {
        val url = if (destLat != 0.0 || destLng != 0.0) {
            "https://www.google.com/maps/dir/?api=1&origin=$storeLat,$storeLng&destination=$destLat,$destLng&travelmode=driving"
        } else {
            "https://www.google.com/maps/search/?api=1&query=$storeLat,$storeLng"
        }
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    private fun muatPetaLeaflet() {
        if (isInEditMode) return
        val key = "$storeLat,$storeLng->$destLat,$destLng|$destLabel"
        if (key == lastLoadedKey) return
        lastLoadedKey = key

        val hasDest = (destLat != 0.0 || destLng != 0.0)
        val safeDestLabel = JSONObject.quote(destLabel)
        val trafficFactor = if (isJamSibuk()) 1.35 else 1.15
        val fallbackDurationMs = estimatedDurationMs
        val startMs = routeStartMs

        val html = """
            <!DOCTYPE html>
            <html>
            <head>
              <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no"/>
              <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"/>
              <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
              <style>
                html, body, #map { margin:0; padding:0; width:100%; height:100%; background:#EEF4EE; }
                .leaflet-control-attribution { font-size: 9px !important; }
                .pin-store {
                  background:#1B5E20; color:#fff; border:2px solid #fff;
                  border-radius:50%; width:18px; height:18px;
                  box-shadow:0 2px 6px rgba(0,0,0,0.35);
                }
                .pin-dest {
                  background:#E65100; color:#fff; border:2px solid #fff;
                  border-radius:50%; width:18px; height:18px;
                  box-shadow:0 2px 6px rgba(0,0,0,0.35);
                }
                .pin-courier {
                  background:#2E7D32; color:#fff; border:2.5px solid #fff;
                  border-radius:50%; width:30px; height:30px;
                  display:flex; align-items:center; justify-content:center;
                  font-size:15px; box-shadow:0 3px 10px rgba(0,0,0,0.45);
                }
              </style>
            </head>
            <body>
              <div id="map"></div>
              <script>
                var sLat = $storeLat, sLng = $storeLng;
                var dLat = $destLat, dLng = $destLng;
                var hasDest = $hasDest;
                var destName = $safeDestLabel;
                var startMs = $startMs;
                var totalDurationMs = $fallbackDurationMs;
                var trafficFactor = $trafficFactor;

                var map = L.map('map', { zoomControl: false }).setView([sLat, sLng], 15);
                L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
                  maxZoom: 19,
                  attribution: '© OpenStreetMap'
                }).addTo(map);

                var storeIcon = L.divIcon({ className: '', html: '<div class="pin-store"></div>', iconSize:[18,18], iconAnchor:[9,9] });
                L.marker([sLat, sLng], { icon: storeIcon }).addTo(map).bindPopup('KemasDulu (Cikutra)');

                if (hasDest) {
                  var destIcon = L.divIcon({ className: '', html: '<div class="pin-dest"></div>', iconSize:[18,18], iconAnchor:[9,9] });
                  L.marker([dLat, dLng], { icon: destIcon }).addTo(map).bindPopup(destName);

                  var bounds = L.latLngBounds([[sLat, sLng], [dLat, dLng]]);
                  map.fitBounds(bounds, { padding: [45, 45] });

                  var courierIcon = L.divIcon({ className: '', html: '<div class="pin-courier">🛵</div>', iconSize:[30,30], iconAnchor:[15,15] });
                  var courier = L.marker([sLat, sLng], { icon: courierIcon, zIndexOffset: 1000 }).addTo(map);
                  var doneLine = L.polyline([], { color: '#43A047', weight: 6, opacity: 0.95 }).addTo(map);

                  function jalankanKurirRealTime(coords, durMs) {
                    if (!coords || coords.length < 2) return;
                    var cum = [0];
                    for (var k = 1; k < coords.length; k++) {
                      var dx = coords[k][0] - coords[k - 1][0];
                      var dy = coords[k][1] - coords[k - 1][1];
                      cum.push(cum[k - 1] + Math.sqrt(dx * dx + dy * dy));
                    }
                    var total = cum[cum.length - 1];
                    if (total <= 0) return;

                    function updatePosisi() {
                      var elapsed = Math.max(0, Date.now() - startMs);
                      var ratio = Math.min(1.0, elapsed / durMs);
                      var target = ratio * total;

                      var idx = 0;
                      while (idx < cum.length - 2 && cum[idx + 1] < target) {
                        idx++;
                      }
                      var segLen = cum[idx + 1] - cum[idx];
                      var t = segLen > 0 ? (target - cum[idx]) / segLen : 0;
                      var lat = coords[idx][0] + (coords[idx + 1][0] - coords[idx][0]) * t;
                      var lng = coords[idx][1] + (coords[idx + 1][1] - coords[idx][1]) * t;

                      courier.setLatLng([lat, lng]);
                      var passed = coords.slice(0, idx + 1);
                      passed.push([lat, lng]);
                      doneLine.setLatLngs(passed);
                      return ratio >= 1.0;
                    }

                    if (!updatePosisi()) {
                      var timer = setInterval(function() {
                        if (updatePosisi()) clearInterval(timer);
                      }, 1000);
                    }
                  }

                  var osrmUrl = 'https://router.project-osrm.org/route/v1/driving/' + sLng + ',' + sLat + ';' + dLng + ',' + dLat + '?overview=full&geometries=geojson';
                  fetch(osrmUrl)
                    .then(function(r) { return r.json(); })
                    .then(function(data) {
                      if (data && data.routes && data.routes.length > 0) {
                        var route = data.routes[0];
                        var latlngs = route.geometry.coordinates.map(function(c) { return [c[1], c[0]]; });
                        var line = L.polyline(latlngs, { color: '#9BB8A0', weight: 5, opacity: 0.85, dashArray: '8,8' }).addTo(map);
                        map.fitBounds(line.getBounds(), { padding: [42, 42] });

                        if (route.duration && route.duration > 0) {
                          totalDurationMs = Math.max(300000, Math.round(route.duration * 1000 * trafficFactor));
                          if (window.AndroidBridge && window.AndroidBridge.onRouteDuration) {
                            window.AndroidBridge.onRouteDuration(route.duration);
                          }
                        }
                        jalankanKurirRealTime(latlngs, totalDurationMs);
                      } else {
                        throw new Error('No route');
                      }
                    })
                    .catch(function() {
                      var fallback = [[sLat, sLng], [dLat, dLng]];
                      L.polyline(fallback, { color: '#9BB8A0', weight: 4, dashArray: '8,8' }).addTo(map);
                      jalankanKurirRealTime(fallback, totalDurationMs);
                    });
                }
              </script>
            </body>
            </html>
        """.trimIndent()

        webView.loadDataWithBaseURL("https://kemasdulu.local/", html, "text/html", "UTF-8", null)
    }

    private fun ringkasAlamat(alamat: String): String {
        val bersih = alamat.replace("\n", " ").trim()
        return if (bersih.length <= 28) bersih else bersih.take(26) + "…"
    }
}