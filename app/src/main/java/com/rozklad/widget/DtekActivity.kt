package com.rozklad.widget

import android.annotation.SuppressLint
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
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
    private val handler = Handler(Looper.getMainLooper())
    private val autoPoll = object : Runnable {
        override fun run() {
            extractSchedule(silent = true)
            handler.postDelayed(this, 2500L)
        }
    }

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
            val saved = DtekStore.load(this@DtekActivity)
            text = "${saved.summary}\n${saved.details}"
            setTextColor(android.graphics.Color.WHITE)
            textSize = 12f
            layoutParams = android.widget.LinearLayout.LayoutParams(0, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val btnExtract = Button(this).apply {
            text = "Зберегти"
            textSize = 12f
            setOnClickListener { extractSchedule(silent = false) }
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
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            addJavascriptInterface(DtekBridge(), "DtekBridge")
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    CookieManager.getInstance().flush()
                    autoFillAddress()
                    extractSchedule(silent = true)
                }
            }
        }
        root.addView(webView)
        setContentView(root)

        webView.loadUrl(DtekStore.DTEK_URL)
    }

    override fun onResume() {
        super.onResume()
        handler.postDelayed(autoPoll, 2500L)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(autoPoll)
        CookieManager.getInstance().flush()
    }

    private fun autoFillAddress() {
        val js = """
            (function() {
              try {
                function setVal(el, val) {
                  if (!el || el.value) return;
                  el.focus();
                  el.value = val;
                  el.dispatchEvent(new Event('input', { bubbles: true }));
                  el.dispatchEvent(new Event('change', { bubbles: true }));
                }
                setVal(document.querySelector('input[name="city"], #city'), '${DtekStore.CITY}');
                setTimeout(function() {
                  setVal(document.querySelector('input[name="street"], #street'), '${DtekStore.STREET}');
                }, 400);
                setTimeout(function() {
                  setVal(document.querySelector('input[name="house_num"], #house_num'), '${DtekStore.HOUSE}');
                }, 800);
              } catch (e) {}
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    private fun extractSchedule(silent: Boolean) {
        val js = """
            (function() {
              try {
                var now = new Date();
                var curHour = now.getHours(); // 0..23
                var curSlot = curHour + 1;    // 1..24
                var text = document.body ? document.body.innerText : '';

                var offSlots = []; // 1..24 where power is off
                var fact = (window.DisconSchedule && window.DisconSchedule.fact) ? window.DisconSchedule.fact : null;

                if (fact && fact.data) {
                  var todayTs = String(Math.floor(new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime() / 1000));
                  var dayObj = fact.data[todayTs] || Object.values(fact.data)[0];
                  if (dayObj) {
                    var grp = dayObj['GPV8.1'] || dayObj['GPV8_1'] || dayObj['8.1'];
                    if (!grp) {
                      var keys = Object.keys(dayObj);
                      for (var k = 0; k < keys.length; k++) {
                        if (keys[k].indexOf('8.1') !== -1 || keys[k].indexOf('8_1') !== -1) {
                          grp = dayObj[keys[k]];
                          break;
                        }
                      }
                    }
                    if (grp) {
                      for (var h = 1; h <= 24; h++) {
                        var st = grp[String(h)];
                        if (st && st !== 'yes') {
                          offSlots.push(h);
                        }
                      }
                    }
                  }
                }

                // Fallback: parse active DOM table cells if DisconSchedule group wasn't found
                if (offSlots.length === 0) {
                  var activeRows = document.querySelectorAll('.discon-fact-table tr, table tr');
                  for (var r = 0; r < activeRows.length; r++) {
                    var cells = activeRows[r].querySelectorAll('td.cell-scheduled, td.cell-scheduled-maybe, td[class*="scheduled"]');
                    if (cells.length >= 24) {
                      for (var c = 0; c < 24; c++) {
                        var cls = cells[c].className || '';
                        if (cls.indexOf('non-scheduled') === -1 && cls.indexOf('scheduled') !== -1) {
                          offSlots.push(c + 1);
                        }
                      }
                      break;
                    }
                  }
                }

                if (offSlots.length > 0) {
                  // Merge consecutive hours into intervals
                  var ranges = [];
                  var start = offSlots[0] - 1;
                  var prev = offSlots[0];
                  for (var i = 1; i < offSlots.length; i++) {
                    if (offSlots[i] === prev + 1) {
                      prev = offSlots[i];
                    } else {
                      ranges.push([start, prev]);
                      start = offSlots[i] - 1;
                      prev = offSlots[i];
                    }
                  }
                  ranges.push([start, prev]);

                  var isOutageNow = offSlots.indexOf(curSlot) !== -1;
                  var nextText = '';
                  if (isOutageNow) {
                    for (var j = 0; j < ranges.length; j++) {
                      if (curHour >= ranges[j][0] && curHour < ranges[j][1]) {
                        nextText = 'до ' + String(ranges[j][1]).padStart(2, '0') + ':00';
                        break;
                      }
                    }
                  } else {
                    for (var j = 0; j < ranges.length; j++) {
                      if (ranges[j][0] > curHour) {
                        nextText = 'до ' + String(ranges[j][0]).padStart(2, '0') + ':00';
                        break;
                      }
                    }
                    if (!nextText) nextText = 'до кінця дня';
                  }

                  var summary = (isOutageNow ? 'Немає світла · ' : 'Світло є · ') + nextText;
                  var rangeStrs = ranges.map(function(rg) {
                    return String(rg[0]).padStart(2, '0') + ':00–' + String(rg[1]).padStart(2, '0') + ':00';
                  });
                  var details = 'Черга 8.1 · ' + rangeStrs.slice(0, 3).join(', ');
                  DtekBridge.onParsed(summary, details, isOutageNow, ${if (silent) "true" else "false"});
                  return;
                }

                // Fallback: emergency/stabilization text notice on the page
                var timeMatch = text.match(/(\d{2}:\d{2}\s*[-–]\s*\d{2}:\d{2})/);
                var hasOffText = /відсутня|відключен|знеструм/i.test(text);
                if (timeMatch) {
                  var s = hasOffText ? ('Немає світла · ' + timeMatch[1]) : ('Світло є · графік ' + timeMatch[1]);
                  DtekBridge.onParsed(s, 'Черга 8.1 · ${DtekStore.STREET} ${DtekStore.HOUSE}', hasOffText, ${if (silent) "true" else "false"});
                } else if (!${if (silent) "true" else "false"}) {
                  DtekBridge.onNoData();
                }
              } catch (e) {}
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    inner class DtekBridge {
        @JavascriptInterface
        fun onParsed(summary: String, details: String, isOutageNow: Boolean, silent: Boolean) {
            val timeStr = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
            DtekStore.save(this@DtekActivity, summary, details, isOutageNow, timeStr)
            runOnUiThread {
                statusTv.text = "$summary\n$details"
                ScheduleWidgetProvider.updateAllWidgets(this@DtekActivity)
                DtekWidgetProvider.updateAllWidgets(this@DtekActivity)
                if (!silent) {
                    Toast.makeText(this@DtekActivity, "Збережено: $summary", Toast.LENGTH_SHORT).show()
                }
            }
        }

        @JavascriptInterface
        fun onNoData() {
            runOnUiThread {
                Toast.makeText(
                    this@DtekActivity,
                    "Спочатку введіть адресу на сторінці ДТЕК нижче",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
