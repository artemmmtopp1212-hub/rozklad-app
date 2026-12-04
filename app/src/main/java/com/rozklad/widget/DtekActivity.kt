package com.rozklad.widget

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class DtekActivity : AppCompatActivity() {

    private lateinit var statusTv: TextView
    private lateinit var webView: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setBackgroundColor(android.graphics.Color.BLACK)
        }

        val topBar = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.HORIZONTAL
            setPadding(24, 20, 24, 16)
            gravity = android.view.Gravity.CENTER_VERTICAL
        }

        statusTv = TextView(this).apply {
            text = "ДТЕК · ${DtekStore.CITY}, ${DtekStore.STREET} ${DtekStore.HOUSE} (Черга ${DtekStore.QUEUE})"
            setTextColor(android.graphics.Color.WHITE)
            textSize = 13f
            layoutParams = android.widget.LinearLayout.LayoutParams(0, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val btnExtract = Button(this).apply {
            text = "Зберегти"
            textSize = 12f
            setOnClickListener { extractSchedule() }
        }

        topBar.addView(statusTv)
        topBar.addView(btnExtract)
        root.addView(topBar)

        webView = WebView(this).apply {
            layoutParams = android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.userAgentString = settings.userAgentString.replace("; wv", "")
            addJavascriptInterface(DtekBridge(), "DtekBridge")
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    extractSchedule()
                }
            }
        }
        root.addView(webView)
        setContentView(root)

        webView.loadUrl(DtekStore.DTEK_URL)
    }

    private fun extractSchedule() {
        val js = """
            (function() {
              try {
                var text = document.body ? document.body.innerText : '';
                var hasOutage = /відключен|стабілізаційн|графік|черга\s*8\.1/i.test(text);
                var fact = (window.DisconSchedule && window.DisconSchedule.fact) ? window.DisconSchedule.fact : null;
                var now = new Date();
                var hour = now.getHours() + 1;
                var summary = '';
                var details = '${DtekStore.STREET} ${DtekStore.HOUSE}';
                var isOutageNow = false;

                if (fact && fact.data) {
                  var todayKey = String(Math.floor(new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime() / 1000));
                  var dayObj = fact.data[todayKey] || Object.values(fact.data)[0];
                  if (dayObj) {
                    var grp = dayObj['GPV8.1'] || dayObj['GPV8_1'] || dayObj['8.1'];
                    if (grp) {
                      var offHours = [];
                      for (var h = 1; h <= 24; h++) {
                        var st = grp[String(h)];
                        if (st && st !== 'yes') {
                          offHours.push((h - 1) + ':00-' + h + ':00');
                          if (h === hour) isOutageNow = true;
                        }
                      }
                      summary = isOutageNow ? 'Черга 8.1 · Немає світла' : 'Черга 8.1 · Світло є';
                      details = offHours.length ? ('Вимкн: ' + offHours.slice(0, 3).join(', ')) : 'Без відключень сьогодні';
                    }
                  }
                }

                if (!summary && hasOutage) {
                  var m = text.match(/(\d{2}:\d{2}\s*[-–]\s*\d{2}:\d{2})/);
                  summary = 'Черга 8.1 · Графік оновлено';
                  if (m) details = 'Час: ' + m[1];
                }

                if (summary) {
                  DtekBridge.onParsed(summary, details, isOutageNow);
                }
              } catch (e) {}
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    inner class DtekBridge {
        @JavascriptInterface
        fun onParsed(summary: String, details: String, isOutageNow: Boolean) {
            val timeStr = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
            DtekStore.save(this@DtekActivity, summary, details, isOutageNow, timeStr)
            runOnUiThread {
                statusTv.text = "$summary ($details)"
                ScheduleWidgetProvider.updateAllWidgets(this@DtekActivity)
                DtekWidgetProvider.updateAllWidgets(this@DtekActivity)
                Toast.makeText(this@DtekActivity, "ДТЕК оновлено: $summary", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
