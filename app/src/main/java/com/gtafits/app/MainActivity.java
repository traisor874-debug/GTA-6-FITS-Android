package com.gtafits.app;

import android.app.Activity;
import android.os.Build;
import android.content.pm.PackageManager;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.ImageView;
import android.animation.ValueAnimator;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.content.Intent;
import android.net.Uri;
import androidx.core.splashscreen.SplashScreen;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import java.io.ByteArrayInputStream;
import java.util.Collections;

public class MainActivity extends Activity {
    private WebView webView;
    private ProgressBar progressBar;
    private SwipeRefreshLayout swipeRefresh;
    private LinearLayout bottomNav;
    private LinearLayout morePanel;
    private boolean moreMenuOpen = false;
    private int collapsedNavHeight = 0;
    private ValueAnimator moreMenuAnimator;
    private TextView[] navLabels;
    private TextView moreDots;
    private ImageView[] navIcons;
    private int selectedNav = 0;
    private static final String HOME = "https://gtafits.com/";
    private FrameLayout customSplash;
    private long splashStartedAt;
    private boolean splashPageReady = false;
    private boolean splashDismissScheduled = false;

    @Override protected void onCreate(Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.rgb(224, 0, 181));
        getWindow().setNavigationBarColor(Color.rgb(58, 8, 111));

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(16, 16, 24));
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets.consumeSystemWindowInsets();
        });

        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.rgb(255, 45, 145)));
        FrameLayout.LayoutParams progressParams = new FrameLayout.LayoutParams(-1, dp(3), android.view.Gravity.TOP);
        root.addView(progressBar, progressParams);

        swipeRefresh = new SwipeRefreshLayout(this);
        swipeRefresh.setColorSchemeColors(Color.rgb(255, 45, 145), Color.rgb(150, 65, 255));
        webView = new WebView(this);
        swipeRefresh.addView(webView, new SwipeRefreshLayout.LayoutParams(-1, -1));
        FrameLayout.LayoutParams webParams = new FrameLayout.LayoutParams(-1, -1);
        webParams.topMargin = dp(3);
        root.addView(swipeRefresh, webParams);

        bottomNav = new LinearLayout(this);
        bottomNav.setOrientation(LinearLayout.VERTICAL);
        bottomNav.setGravity(android.view.Gravity.BOTTOM);
        bottomNav.setPadding(dp(2), dp(2), dp(2), dp(2));
        updateMoreShell();

        morePanel = buildMorePanel();
        bottomNav.addView(morePanel, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout navRow = new LinearLayout(this);
        navRow.setOrientation(LinearLayout.HORIZONTAL);
        navRow.setGravity(android.view.Gravity.CENTER);
        navRow.setPadding(dp(10), dp(3), dp(10), dp(3));
        String[] navItems = {"OUTFITS", "ITEMS", "STORES", "MORE"};
        int[] navDrawablesInactive = {R.drawable.nav_outfits, R.drawable.nav_items, R.drawable.nav_stores, R.drawable.nav_more};
        navLabels = new TextView[navItems.length];
        navIcons = new ImageView[navItems.length];

        for (int i = 0; i < navItems.length; i++) {
            final int index = i;
            LinearLayout tab = new LinearLayout(this);
            tab.setOrientation(LinearLayout.VERTICAL);
            tab.setGravity(android.view.Gravity.CENTER);
            tab.setPadding(dp(3), dp(2), dp(3), dp(2));
            navIcons[i] = new ImageView(this);
            navIcons[i].setImageResource(navDrawablesInactive[i]);
            navIcons[i].setScaleType(ImageView.ScaleType.FIT_CENTER);
            navIcons[i].setPadding(0, 0, 0, 0);
            navLabels[i] = new TextView(this);
            navLabels[i].setText(navItems[i]);
            navLabels[i].setTextSize(10);
            navLabels[i].setLetterSpacing(0.08f);
            navLabels[i].setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            navLabels[i].setGravity(android.view.Gravity.CENTER);
            if (i == 3) {
                navIcons[i].setVisibility(View.GONE);
                moreDots = new TextView(this);
                moreDots.setText("•••");
                moreDots.setTextSize(19);
                moreDots.setLetterSpacing(0.12f);
                moreDots.setGravity(android.view.Gravity.CENTER);
                moreDots.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
                moreDots.setTextColor(Color.rgb(255, 45, 165));
                tab.addView(moreDots, new LinearLayout.LayoutParams(-1, dp(23)));
            } else {
                tab.addView(navIcons[i], new LinearLayout.LayoutParams(dp(35), dp(31)));
            }
            tab.addView(navLabels[i], new LinearLayout.LayoutParams(-1, dp(17)));
            navRow.addView(tab, new LinearLayout.LayoutParams(0, dp(62), 1));
            tab.setOnClickListener(v -> {
                selectedNav = index;
                refreshBottomNav();
                if (index == 3) {
                    toggleMoreMenu();
                    return;
                }
                if (moreMenuOpen) closeMoreMenu();
                openWebsiteSection(navItems[index]);
            });
        }
        bottomNav.addView(navRow, new LinearLayout.LayoutParams(-1, -2));
        refreshBottomNav();
        FrameLayout.LayoutParams navParams = new FrameLayout.LayoutParams(-1, -2, android.view.Gravity.BOTTOM);
        navParams.leftMargin = dp(16);
        navParams.rightMargin = dp(16);
        navParams.bottomMargin = dp(7);
        root.addView(bottomNav, navParams);
        bottomNav.post(() -> { collapsedNavHeight = bottomNav.getHeight(); android.view.ViewGroup.LayoutParams p = bottomNav.getLayoutParams(); p.height = collapsedNavHeight; bottomNav.setLayoutParams(p); });
        customSplash = buildCustomSplash();
        splashStartedAt = System.currentTimeMillis();
        root.addView(customSplash, new FrameLayout.LayoutParams(-1, -1));
        customSplash.setAlpha(1f);
        customSplash.setVisibility(View.VISIBLE);
        customSplash.postDelayed(() -> dismissCustomSplash(), 2800);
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
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                if (isAdvertisingRequest(request.getUrl())) {
                    return new WebResourceResponse("text/plain", "UTF-8", 200, "OK",
                            Collections.emptyMap(), new ByteArrayInputStream(new byte[0]));
                }
                return super.shouldInterceptRequest(view, request);
            }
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
                hideAdvertisingElements();
                splashPageReady = true;
                dismissCustomSplash();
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

    private FrameLayout buildCustomSplash() {
        FrameLayout overlay = new FrameLayout(this);
        SplashBackdrop backdrop = new SplashBackdrop(this);
        overlay.addView(backdrop, new FrameLayout.LayoutParams(-1, -1));

        ImageView appIcon = new ImageView(this);
        appIcon.setImageResource(R.mipmap.gtafits_launcher);
        appIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        appIcon.setElevation(dp(12));
        FrameLayout.LayoutParams iconParams = new FrameLayout.LayoutParams(dp(226), dp(226),
                android.view.Gravity.CENTER);
        overlay.addView(appIcon, iconParams);
        appIcon.setAlpha(0f);
        appIcon.setScaleX(0.88f);
        appIcon.setScaleY(0.88f);
        appIcon.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(680)
                .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
        return overlay;
    }

    private void dismissCustomSplash() {
        if (customSplash == null || customSplash.getVisibility() != View.VISIBLE || splashDismissScheduled) return;
        if (!splashPageReady && System.currentTimeMillis() - splashStartedAt < 2600) return;
        splashDismissScheduled = true;
        long elapsed = System.currentTimeMillis() - splashStartedAt;
        long delay = Math.max(0, 900 - elapsed);
        customSplash.postDelayed(() -> {
            if (customSplash == null || customSplash.getVisibility() != View.VISIBLE) return;
            customSplash.animate().alpha(0f).setDuration(280)
                    .setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator())
                    .withEndAction(() -> customSplash.setVisibility(View.GONE)).start();
        }, delay);
    }

    private static class SplashBackdrop extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        SplashBackdrop(Activity activity) { super(activity); }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight();
            paint.setShader(new android.graphics.LinearGradient(0, 0, 0, h,
                    new int[]{0xFFE000B5, 0xFFFF168F, 0xFFFF7650, 0xFFB51A9C, 0xFF3A086F},
                    new float[]{0f, 0.27f, 0.49f, 0.73f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, paint);

            paint.setShader(new RadialGradient(w * 0.91f, h * 0.37f, w * 0.72f,
                    new int[]{0xFFFF9A28, 0x88FF7A35, 0x00FF7A35},
                    new float[]{0f, 0.48f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, paint);

            paint.setShader(new RadialGradient(w * 0.12f, h * 0.52f, w * 0.58f,
                    new int[]{0x66FF2D9B, 0x22FF2D9B, 0x00FF2D9B},
                    new float[]{0f, 0.58f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, paint);
            paint.setShader(null);
        }
    }

    private void updateMoreShell() {
        GradientDrawable shell = new GradientDrawable();
        shell.setColor(Color.rgb(7, 6, 10));
        shell.setCornerRadius(dp(25));
        shell.setStroke(dp(1), Color.rgb(65, 58, 70));
        bottomNav.setBackground(shell);
        bottomNav.setClipToOutline(true);
        bottomNav.setClipChildren(true);
    }

    private LinearLayout buildMorePanel() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        panel.setPadding(dp(14), dp(7), dp(14), dp(6));
        panel.setBackgroundColor(Color.TRANSPARENT);
        panel.setVisibility(View.GONE);

        View handle = new View(this);
        GradientDrawable handleBg = new GradientDrawable();
        handleBg.setColor(Color.rgb(205, 198, 207));
        handleBg.setCornerRadius(dp(8));
        handle.setBackground(handleBg);
        LinearLayout.LayoutParams handleParams = new LinearLayout.LayoutParams(dp(46), dp(5));
        handleParams.bottomMargin = dp(8);
        panel.addView(handle, handleParams);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER);
        String[] labels = {"MAP", "GUIDES", "CHALLENGES", "CREATORS", "DISCORD"};
        int[] icons = {R.drawable.ic_more_map, R.drawable.ic_more_guides,
                R.drawable.ic_more_challenges, R.drawable.ic_more_creators, R.drawable.ic_more_discord};
        for (int i = 0; i < labels.length; i++) {
            final String label = labels[i];
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(android.view.Gravity.CENTER);
            GradientDrawable cardBg = new GradientDrawable();
            cardBg.setColor(Color.rgb(31, 12, 29));
            cardBg.setCornerRadius(dp(19));
            cardBg.setStroke(dp(1), Color.rgb(77, 24, 68));
            card.setBackground(cardBg);
            ImageView icon = new ImageView(this);
            icon.setImageResource(icons[i]);
            icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            card.addView(icon, new LinearLayout.LayoutParams(dp(31), dp(31)));
            TextView title = new TextView(this);
            title.setText(label);
            title.setTextColor(Color.WHITE);
            title.setTextSize(11);
            title.setLetterSpacing(0.01f);
            title.setTypeface(android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.BOLD));
            title.setGravity(android.view.Gravity.CENTER);
            LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, dp(23));
            titleParams.topMargin = dp(3);
            card.addView(title, titleParams);
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(0, dp(74), 1);
            if (i > 0) cardParams.leftMargin = dp(7);
            row.addView(card, cardParams);
            card.setOnClickListener(v -> {
                closeMoreMenu();
                openWebsiteMenuItem(label);
            });
        }
        panel.addView(row, new LinearLayout.LayoutParams(-1, dp(74)));

        View divider = new View(this);
        GradientDrawable line = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.rgb(255, 38, 155), Color.rgb(170, 65, 255), Color.rgb(255, 38, 155)});
        divider.setBackground(line);
        LinearLayout.LayoutParams lineParams = new LinearLayout.LayoutParams(-1, dp(2));
        lineParams.topMargin = dp(8);
        panel.addView(divider, lineParams);
        return panel;
    }

    private void toggleMoreMenu() {
        if (moreMenuOpen) closeMoreMenu();
        else openMoreMenu();
    }

    private void openMoreMenu() {
        if (morePanel == null || moreMenuOpen) return;
        moreMenuOpen = true;
        if (moreMenuAnimator != null) moreMenuAnimator.cancel();
        morePanel.setVisibility(View.VISIBLE);
        morePanel.setAlpha(0f);
        morePanel.setTranslationY(dp(8));

        bottomNav.post(() -> {
            if (!moreMenuOpen) return;
            int width = bottomNav.getWidth();
            morePanel.measure(
                    View.MeasureSpec.makeMeasureSpec(width - dp(4), View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            int targetHeight = (collapsedNavHeight > 0 ? collapsedNavHeight : navRowHeightFallback())
                    + morePanel.getMeasuredHeight();
            android.view.ViewGroup.LayoutParams lp = bottomNav.getLayoutParams();
            int startHeight = bottomNav.getHeight();
            moreMenuAnimator = ValueAnimator.ofInt(startHeight, targetHeight);
            moreMenuAnimator.setDuration(360);
            moreMenuAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
            moreMenuAnimator.addUpdateListener(a -> {
                lp.height = (int) a.getAnimatedValue();
                bottomNav.setLayoutParams(lp);
            });
            moreMenuAnimator.start();
            morePanel.animate().alpha(1f).translationY(0f).setDuration(300)
                    .setInterpolator(new AccelerateDecelerateInterpolator()).start();
        });
    }

    private int navRowHeightFallback() {
        return dp(62);
    }

    private void closeMoreMenu() {
        if (morePanel == null || !moreMenuOpen) return;
        moreMenuOpen = false;
        selectedNav = -1;
        refreshBottomNav();
        if (moreMenuAnimator != null) moreMenuAnimator.cancel();
        int startHeight = bottomNav.getHeight();
        android.view.ViewGroup.LayoutParams lp = bottomNav.getLayoutParams();
        moreMenuAnimator = ValueAnimator.ofInt(startHeight,
                collapsedNavHeight > 0 ? collapsedNavHeight : navRowHeightFallback());
        moreMenuAnimator.setDuration(300);
        moreMenuAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        moreMenuAnimator.addUpdateListener(a -> {
            lp.height = (int) a.getAnimatedValue();
            bottomNav.setLayoutParams(lp);
        });
        morePanel.animate().alpha(0f).translationY(dp(8)).setDuration(220)
                .setInterpolator(new AccelerateDecelerateInterpolator()).start();
        moreMenuAnimator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator animation) {
                if (moreMenuOpen) return;
                morePanel.setVisibility(View.GONE);
                morePanel.setAlpha(1f);
                morePanel.setTranslationY(0f);
                lp.height = collapsedNavHeight > 0 ? collapsedNavHeight : navRowHeightFallback();
                bottomNav.setLayoutParams(lp);
            }
        });
        moreMenuAnimator.start();
    }

    private void openWebsiteSection(String label) {
        String js = "(function(){"
                + "var wanted=" + org.json.JSONObject.quote(label) + ";"
                + "var els=[...document.querySelectorAll('a,button,[role=button],[role=tab]')];"
                + "var el=els.find(e=>(e.innerText||e.textContent||'').trim().toUpperCase()===wanted);"
                + "if(el)el.click();"
                + "function toTop(){window.scrollTo(0,0);"
                + "if(document.scrollingElement)document.scrollingElement.scrollTop=0;"
                + "document.documentElement.scrollTop=0;document.body.scrollTop=0;}"
                + "toTop();setTimeout(toTop,120);setTimeout(toTop,350);setTimeout(toTop,700);"
                + "})();";
        webView.evaluateJavascript(js, null);
    }

    private void openWebsiteMenuItem(String label) {
        String js = "(function(){var wanted=" + org.json.JSONObject.quote(label) +
                ";var els=[...document.querySelectorAll('a,button,[role=button],[role=tab]')];" +
                "var el=els.find(e=>(e.innerText||e.textContent||'').trim().toUpperCase()===wanted);" +
                "if(el)el.click();})();";
        webView.evaluateJavascript(js, null);
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void refreshBottomNav() {
        if (navLabels == null) return;
        for (int i = 0; i < navLabels.length; i++) {
            boolean active = i == selectedNav;
            navLabels[i].setTextColor(active ? Color.rgb(255, 72, 160) : Color.rgb(225, 225, 230));
            if (i == 3 && moreDots != null) moreDots.setTextColor(active ? Color.rgb(255, 45, 165) : Color.rgb(145, 145, 158));
            navIcons[i].setImageResource(active
                    ? new int[]{R.drawable.nav_outfits_active, R.drawable.nav_items_active, R.drawable.nav_stores_active, R.drawable.nav_more_active}[i]
                    : new int[]{R.drawable.nav_outfits, R.drawable.nav_items, R.drawable.nav_stores, R.drawable.nav_more}[i]);
            navIcons[i].clearColorFilter();
            View tab = (View) navLabels[i].getParent();
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(active ? Color.rgb(38, 20, 39) : Color.TRANSPARENT);
            bg.setCornerRadius(dp(18));
            if (active) bg.setStroke(dp(2), Color.rgb(190, 24, 126));
            tab.setBackground(bg);
        }
    }

    // Bloqueo limitado a solicitudes publicitarias; no modifica la web ni sus funciones.
    private boolean isAdvertisingRequest(Uri uri) {
        if (uri == null) return false;
        String host = uri.getHost();
        if (host == null) return false;
        host = host.toLowerCase(java.util.Locale.US);
        String url = uri.toString().toLowerCase(java.util.Locale.US);

        String[] adHosts = {
                "doubleclick.net", "googlesyndication.com", "googleadservices.com",
                "adservice.google.com", "pagead2.googlesyndication.com",
                "adnxs.com", " amazon-adsystem.com", "taboola.com",
                "outbrain.com", "criteo.com", "criteo.net", "scorecardresearch.com",
                "casalemedia.com", " pubmatic.com", "openx.net", " rubiconproject.com",
                "advertising.com", "adform.net", " thetradedesk.com"
        };
        for (String domain : adHosts) {
            domain = domain.trim();
            if (host.equals(domain) || host.endsWith("." + domain)) return true;
        }

        // Rutas habituales de anuncios servidos desde el propio dominio.
        return url.contains("/ads/") || url.contains("/adserver/") ||
                url.contains("/advertising/") || url.contains("/pagead/") ||
                url.contains("ad_type=") || url.contains("adunit=");
    }

    private void hideAdvertisingElements() {
        String js = "(function(){"
                + "var css='ins.adsbygoogle,.adsbygoogle,[data-ad],[data-ad-slot],"
                + "iframe[src*=\\\"doubleclick\\\"],iframe[src*=\\\"googlesyndication\\\"],"
                + "iframe[src*=\\\"googleadservices\\\"],"
                + "[id^=\\\"google_ads\\\"],[id^=\\\"ad-container\\\"],"
                + "[class^=\\\"ad-container\\\"],[class*=\\\" ad-slot\\\"],"
                + "[class*=\\\"advertisement\\\"],[class*=\\\"sponsor-banner\\\"]"
                + "{display:none!important;visibility:hidden!important;height:0!important;"
                + "min-height:0!important;max-height:0!important;margin:0!important;padding:0!important;}'"
                + ";if(!document.getElementById('gtafits-app-ad-style')){var s=document.createElement('style');"
                + "s.id='gtafits-app-ad-style';s.textContent=css;document.head.appendChild(s);}"
                + "})();";
        webView.evaluateJavascript(js, null);
    }

    private void hideWebsiteCategoryRow() {
        String js = "(function(){"
            + "var names=['OUTFITS','ITEMS','STORES','MORE'];"
            + "var els=[...document.querySelectorAll('a,button,[role=button],[role=tab]')];"
            + "var hits=els.filter(e=>names.includes((e.innerText||e.textContent||'').trim().toUpperCase()));"
            + "if(hits.length>=3){var best=null;for(var e of hits){var p=e.parentElement;for(var i=0;p&&i<5;i++,p=p.parentElement){var count=[...p.querySelectorAll('a,button,[role=button],[role=tab]')].filter(x=>names.includes((x.innerText||x.textContent||'').trim().toUpperCase())).length;if(count>=3){best=p;break;}}if(best)break;}if(best)best.style.setProperty('display','none','important');}"
            + "})();";
        webView.evaluateJavascript(js, null);
    }

    @Override protected void onResume() {
        super.onResume();
        if (webView != null) webView.onResume();
        getSharedPreferences("gtafits_notifications", MODE_PRIVATE).edit().putBoolean("app_foreground", true).apply();
    }
    @Override protected void onPause() {
        getSharedPreferences("gtafits_notifications", MODE_PRIVATE).edit().putBoolean("app_foreground", false).apply();
        if (webView != null) webView.onPause();
        super.onPause();
    }
    @Override protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (webView != null) webView.saveState(outState);
    }
    @Override public void onBackPressed() {
        if (moreMenuOpen) {
            closeMoreMenu();
        } else if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
    @Override protected void onDestroy() {
        if (webView != null) { webView.stopLoading(); webView.destroy(); }
        super.onDestroy();
    }
}
