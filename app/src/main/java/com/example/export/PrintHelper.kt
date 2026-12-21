package com.example.export

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient

/**
 * Safe Android PrintManager helper using a locked-down WebView (JavaScript & file access disabled).
 * Holds a reference until the print job starts so WebView is not GC'd mid-load.
 */
object PrintHelper {
    private var activeWebView: WebView? = null

    fun printHtml(context: Context, jobName: String, html: String) {
        val webView = WebView(context).apply {
            settings.javaScriptEnabled = false
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.loadsImagesAutomatically = false
            settings.blockNetworkLoads = true
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = true

                override fun onPageFinished(view: WebView, url: String?) {
                    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                    if (printManager != null) {
                        val adapter = view.createPrintDocumentAdapter(jobName)
                        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
                    }
                    activeWebView = null
                }
            }
        }
        activeWebView = webView
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }
}
