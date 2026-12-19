package com.drivedeck.launcher.qwen

import android.annotation.SuppressLint
import android.content.Context
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.LinearLayout

class MapWebView(context: Context) : WebView(context) {

    init {
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.setSupportZoom(false)
        settings.builtInZoomControls = false
        webViewClient = WebViewClient()
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        loadMap(0.0, 0.0)
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun loadMap(lat: Double, lon: Double) {
        val html = """
            <!DOCTYPE html>
            <html>
            <head>
                <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
                <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
                <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
                <style>
                    body { margin: 0; padding: 0; background: #0F172A; }
                    #map { width: 100vw; height: 100vh; }
                    .leaflet-control-attribution { display: none; }
                    .dark-tiles { filter: invert(1) hue-rotate(180deg) saturate(0.7) brightness(0.92); }
                </style>
            </head>
            <body>
                <div id="map"></div>
                <script>
                    var map = L.map('map', { zoomControl: false, attributionControl: false }).setView([$lat, $lon], 13);
                    L.tileLayer('https://basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}.png?key=cb1_5sog_1_b0da11d743f1d81c096fa6dc', {
                        maxZoom: 19, className: 'dark-tiles'
                    }).addTo(map);
                    L.marker([$lat, $lon]).addTo(map);
                    window.updateMap = function(lat, lon) {
                        map.setView([lat, lon], 14);
                    };
                </script>
            </body>
            </html>
        """.trimIndent()
        loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }
}
