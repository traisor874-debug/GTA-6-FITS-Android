package com.gtafits.app;

import android.app.Activity;
import android.os.Build;
import android.content.pm.PackageManager;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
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
import android.widget.ImageView;
import android.content.Intent;
import android.net.Uri;
import androidx.core.splashscreen.SplashScreen;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

public class MainActivity extends Activity {
    private WebView webView;
    private ProgressBar progressBar;
    private SwipeRefreshLayout swipeRefresh;
    private LinearLayout bottomNav;
    private TextView[] navLabels;
    private ImageView[] navIcons;
    private int selectedNav = 0;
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
        bottomNav.setOrientation(LinearLayout.VERTICAL);
        bottomNav.setBackgroundColor(Color.rgb(9, 9, 15));

        View accentLine = new View(this);
        GradientDrawable accent = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.rgb(255, 45, 145), Color.rgb(155, 75, 255), Color.rgb(255, 45, 145)});
        accentLine.setBackground(accent);
        bottomNav.addView(accentLine, new LinearLayout.LayoutParams(-1, dp(2)));

        LinearLayout navRow = new LinearLayout(this);
        navRow.setOrientation(LinearLayout.HORIZONTAL);
        navRow.setGravity(android.view.Gravity.CENTER);
        navRow.setPadding(dp(5), dp(7), dp(5), dp(7));
        String[] navItems = {"OUTFITS", "ITEMS", "STORES", "MORE"};
        int[] navDrawablesInactive = {R.drawable.nav_outfits, R.drawable.nav_items, R.drawable.nav_stores, R.drawable.nav_more};
        int[] navDrawablesActive = {R.drawable.nav_outfits_active, R.drawable.nav_items_active, R.drawable.nav_stores_active, R.drawable.nav_more_active};
        navLabels = new TextView[navItems.length];
        navIcons = new ImageView[navItems.length];

        for (int i = 0; i < navItems.length; i++) {
            final int index = i;
            LinearLayout tab = new LinearLayout(this);
            tab.setOrientation(LinearLayout.VERTICAL);
            tab.setGravity(android.view.Gravity.CENTER);
            tab.setPadding(dp(3), dp(5), dp(3), dp(5));
            navIcons[i] = new ImageView(this);
            navIcons[i].setImageResource(navDrawablesInactive[i]);
            navIcons[i].setScaleType(ImageView.ScaleType.FIT_CENTER);
            navIcons[i].setPadding(dp(5), dp(2), dp(5), dp(2));
            navLabels[i] = new TextView(this);
            navLabels[i].setText(navItems[i]);
            navLabels[i].setTextSize(10);
            navLabels[i].setLetterSpacing(0.08f);
            navLabels[i].setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            navLabels[i].setGravity(android.view.Gravity.CENTER);
            tab.addView(navIcons[i], new LinearLayout.LayoutParams(dp(30), dp(27)));
            tab.addView(navLabels[i], new LinearLayout.LayoutParams(-1, dp(17)));
            navRow.addView(tab, new LinearLayout.LayoutParams(0, dp(52), 1));
            tab.setOnClickListener(v -> {
                selectedNav = index;
                refreshBottomNav();
                webView.evaluateJavascript("(function(){var wanted='" + navItems[index] + "';var els=[...document.querySelectorAll('a,button,[role=button],[role=tab]')];var el=els.find(e=>(e.innerText||e.textContent||'').trim().toUpperCase()===wanted);if(el)el.click();})()", null);
            });
        }
        bottomNav.addView(navRow, new LinearLayout.LayoutParams(-1, -2));
        refreshBottomNav();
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

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void refreshBottomNav() {
        if (navLabels == null) return;
        for (int i = 0; i < navLabels.length; i++) {
            boolean active = i == selectedNav;
            navLabels[i].setTextColor(active ? Color.rgb(255, 72, 160) : Color.rgb(145, 145, 158));
            navIcons[i].setImageResource(active
                    ? new int[]{R.drawable.nav_outfits_active, R.drawable.nav_items_active, R.drawable.nav_stores_active, R.drawable.nav_more_active}[i]
                    : new int[]{R.drawable.nav_outfits, R.drawable.nav_items, R.drawable.nav_stores, R.drawable.nav_more}[i]);
            navIcons[i].clearColorFilter();
            View tab = (View) navLabels[i].getParent();
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(active ? Color.rgb(38, 20, 39) : Color.TRANSPARENT);
            bg.setCornerRadius(dp(10));
            if (active) bg.setStroke(dp(1), Color.rgb(95, 42, 91));
            tab.setBackground(bg);
        }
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
