package com.tameemkhan.finora;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsetsController;
import android.webkit.*;

// Status/navigation bar colors and onBackPressed are deprecated on new Android versions
// but still work for targetSdk 34, the target of this app.
@SuppressWarnings("deprecation")
public class MainActivity extends Activity {
    private static final String HOST = "khantameem29.github.io";
    private static final String HOME = "https://khantameem29.github.io/finora/";
    private WebView web;
    private ValueCallback<Uri[]> fileCb;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        applyBars(true);
        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#0A0A12"));
        setContentView(web);
        web.addJavascriptInterface(new ThemeBridge(), "AndroidTheme");
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                // the app itself stays inside; other links (GitHub, email...) open outside
                Uri u = r.getUrl();
                if (HOST.equals(u.getHost()) && u.getPath() != null && u.getPath().startsWith(Uri.parse(HOME).getPath())) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, r.getUrl())); } catch (Exception e) { }
                return true;
            }
            @Override public void onPageFinished(WebView v, String url) {
                // keep the phone's status and navigation bars in step with the app's day/night theme
                v.evaluateJavascript(THEME_WATCH, null);
            }
            @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (r.isForMainFrame()) { applyBars(true); v.loadDataWithBaseURL(null,
                    "<html><body style='margin:0;height:100vh;display:flex;align-items:center;justify-content:center;background:#0A0A12;color:#CBD5E1;font-family:sans-serif;text-align:center;padding:24px;box-sizing:border-box'>"
                    + "<div><h2 style='color:#fff'>First start needs internet</h2><p>Connect to the internet once to set up Finora. After that it works offline: everything runs on your phone.</p>"
                    + "<a href='" + HOME + "' style='display:inline-block;margin-top:12px;padding:12px 22px;border-radius:10px;background:#8B5CF6;color:#fff;text-decoration:none;font-weight:600'>Try again</a></div></body></html>",
                    "text/html", "utf-8", null); }
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (fileCb != null) fileCb.onReceiveValue(null);
                fileCb = cb;
                try { startActivityForResult(p.createIntent(), 42); } catch (Exception e) { fileCb = null; return false; }
                return true;
            }
        });
        if (b != null) web.restoreState(b); else web.loadUrl(HOME);
    }

    private static final String DARK = "#0A0A12", LIGHT = "#F6F5FF";
    private static final String THEME_WATCH =
        "(function(){if(window.__themeWatch||!window.AndroidTheme)return;var h=document.documentElement;"
        + "var f=function(){AndroidTheme.setDark(h.classList.contains('dark'))};"
        + "window.__themeWatch=new MutationObserver(f);window.__themeWatch.observe(h,{attributes:true,attributeFilter:['class']});f();})()";

    private class ThemeBridge {
        @JavascriptInterface public void setDark(final boolean dark) {
            runOnUiThread(new Runnable() { @Override public void run() { applyBars(dark); } });
        }
    }

    private void applyBars(boolean dark) {
        int color = Color.parseColor(dark ? DARK : LIGHT);
        getWindow().setStatusBarColor(color);
        getWindow().setNavigationBarColor(color);
        if (web != null) web.setBackgroundColor(color);
        // dark icons on the light bars in day mode, light icons on the dark bars at night
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsController c = getWindow().getInsetsController();
            int m = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            if (c != null) c.setSystemBarsAppearance(dark ? 0 : m, m);
        } else {
            View decor = getWindow().getDecorView();
            int flags = decor.getSystemUiVisibility();
            int lightIcons = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) lightIcons |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            decor.setSystemUiVisibility(dark ? (flags & ~lightIcons) : (flags | lightIcons));
        }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (req == 42 && fileCb != null) { fileCb.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data)); fileCb = null; }
        else super.onActivityResult(req, res, data);
    }
    @Override protected void onSaveInstanceState(Bundle o) { super.onSaveInstanceState(o); web.saveState(o); }
    @Override public void onBackPressed() { if (web.canGoBack()) web.goBack(); else super.onBackPressed(); }
}
