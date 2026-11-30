package com.gtafits.app;

import android.app.Activity;
import android.os.Build;
import android.content.pm.PackageManager;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import android.os.Bundle;
import android.graphics.Color;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.content.Intent;
import android.net.Uri;
import androidx.core.splashscreen.SplashScreen;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

public class MainActivity extends Activity {
    private WebView webView;
    private ProgressBar progressBar;
    private SwipeRefreshLayout swipeRefresh;
    private LinearLayout bottomNav;
    private static final String HOME = "https://gtafits.com/";

    @Override protected void onCreate(Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.rgb(16, 16, 24));
        getWindow().setNavigationBarColor(Color.BLACK);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(16, 16, 24));
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets.consumeSystemWindowInsets();
        });

        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.rgb(255, 45, 145)));
        root.addView(progressBar, new LinearLayout.LayoutParams(-1, 3));

        swipeRefresh = new SwipeRefreshLayout(this);
        swipeRefresh.setColorSchemeColors(Color.rgb(255, 45, 145), Color.rgb(150, 65, 255));
        webView = new WebView(this);
        swipeRefresh.addView(webView, new SwipeRefreshLayout.LayoutParams(-1, -1));
        root.addView(swipeRefresh, new LinearLayout.LayoutParams(-1, 0, 1));
        bottomNav = new LinearLayout(this);
        bottomNav.setOrientation(LinearLayout.HORIZONTAL);
        bottomNav.setGravity(android.view.Gravity.CENTER);
        bottomNav.setBackgroundColor(Color.rgb(10, 10, 16));
        String[] navItems = {"OUTFITS", "ITEMS", "STORES", "MORE"};
        for (String item : navItems) {
            TextView tab = new TextView(this);
            tab.setText(item);
            tab.setTextColor(Color.WHITE);
            tab.setTextSize(12);
            tab.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            tab.setGravity(android.view.Gravity.CENTER);
            tab.setPadding(4, 15, 4, 15);
            tab.setBackgroundColor(Color.TRANSPARENT);
            bottomNav.addView(tab, new LinearLayout.LayoutParams(0, -2, 1));
            tab.setOnClickListener(v -> webView.evaluateJavascript("(function(){var wanted='" + item + "';var els=[...document.querySelectorAll('a,button,[role=button], [role=tab]')];var el=els.find(e=>(e.innerText||e.textContent||'').trim().toUpperCase()===wanted);if(el)el.click();})()", null));
        }
        root.addView(bottomNav, new LinearLayout.LayoutParams(-1, -2));
        setContentView(root);
        NotificationScheduler.ensureScheduled(this);
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 410);
        }
        root.requestApplyInsets();

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(true);
        settings.setSupportMultipleWindows(false);

        CookieManager cookies = CookieManager.getInstance();
        cookies.setAcceptCookie(true);
        cookies.setAcceptThirdPartyCookies(webView, true);
        swipeRefresh.setOnRefreshListener(() -> webView.reload());

        webView.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String host = uri.getHost();
                if (host != null && (host.equalsIgnoreCase("gtafits.com") || host.endsWith(".gtafits.com"))) return false;
                if ("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme())) {
                    startActivity(new Intent(Intent.ACTION_VIEW, uri));
                    return true;
                }
                return true;
            }
            @Override public void onPageFinished(WebView view, String url) {
                swipeRefresh.setRefreshing(false);
                hideWebsiteCategoryRow();
            }
        });
        webView.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView view, int progress) {
                progressBar.setProgress(progress);
                progressBar.setVisibility(progress >= 100 ? View.GONE : View.VISIBLE);
                if (progress >= 100) swipeRefresh.setRefreshing(false);
            }
        });

        if (savedInstanceState == null) webView.loadUrl(HOME);
        else webView.restoreState(savedInstanceState);
    }

    private void hideWebsiteCategoryRow() {
        String js = "(function(){var names=['OUTFITS','ITEMS','STORES','MORE'];var els=[...document.querySelectorAll('a,button,[role=button],[role=tab]')];var hits=els.filter(e=>names.includes((e.innerText||e.textContent||'').trim().toUpperCase()));if(hits.length<3)return;var best=null;for(var e of hits){var p=e.parentElement;for(var i=0;p&&i<5;i++,p=p.parentElement){var count=[...p.querySelectorAll('a,button,[role=button],[role=tab]')].filter(x=>names.includes((x.innerText||x.textContent||'').trim().toUpperCase())).length;if(count>=3){best=p;break;}}if(best)break;}if(best)best.style.setProperty('display','none','important');})();";
        webView.evaluateJavascript(js, null);
    }

    @Override protected void onResume() {
        super.onResume();
        getSharedPreferences("gtafits_notifications", MODE_PRIVATE).edit().putBoolean("app_foreground", true).apply();
    }
    @Override protected void onPause() {
        getSharedPreferences("gtafits_notifications", MODE_PRIVATE).edit().putBoolean("app_foreground", false).apply();
        super.onPause();
    }
    @Override protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (webView != null) webView.saveState(outState);
    }
    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
    @Override protected void onDestroy() {
        if (webView != null) { webView.stopLoading(); webView.destroy(); }
        super.onDestroy();
    }
}
