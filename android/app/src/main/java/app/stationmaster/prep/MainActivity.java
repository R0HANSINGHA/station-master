package app.stationmaster.prep;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.window.OnBackInvokedDispatcher;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

/**
 * Opens the live Station Master site full screen. The site keeps itself up to date and, after the first
 * visit, works offline through its own service worker, so this app never needs reinstalling for a new version.
 * Progress is stored by the page (local storage) and survives updates.
 *
 * The Google Play version also shows one AdMob banner under the page (see AdSupport); the page tells the app
 * to hide it while a test or practice session is running.
 */
public class MainActivity extends Activity {
    static final String HOME = "https://r0hansingha.github.io/station-master/";
    static final String OFFLINE = "file:///android_asset/offline.html";
    private WebView web;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);   // progress is kept in the page's local storage
        s.setAllowFileAccess(false);    // the small offline notice is still reachable at file:///android_asset/
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        // lets the page know it is running inside the Android app (it then hides the web-only cards)
        s.setUserAgentString(s.getUserAgentString() + " StationMasterApp/2");
        web.setWebViewClient(new Client(this));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.addView(web, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        FrameLayout adSlot = new FrameLayout(this);
        adSlot.setVisibility(View.GONE);
        root.addView(adSlot, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(root);

        fitSystemBars(root);
        AdSupport.attach(this, adSlot, web);   // does nothing in the sideload APK
        registerBackHandler();
        web.loadUrl(HOME);
    }

    /**
     * Apps built for Android 15 and later are drawn edge to edge, under the status bar, the navigation bar and the
     * keyboard. Keep the page clear of them. Older targets are already laid out by the system.
     */
    private void fitSystemBars(View root) {
        if (Build.VERSION.SDK_INT < 30 || getApplicationInfo().targetSdkVersion < 35) return;
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsets.CONSUMED;
        });
    }

    /** Android 13 and later send Back to a registered handler; apps built for Android 16 no longer get onBackPressed. */
    private void registerBackHandler() {
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::goBackOrExit);
        }
    }

    private void goBackOrExit() {
        if (web != null && web.canGoBack()) web.goBack();
        else finish();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    @Override protected void onPause() { AdSupport.onPause(); super.onPause(); }
    @Override protected void onResume() { super.onResume(); AdSupport.onResume(); }
    @Override protected void onDestroy() { AdSupport.onDestroy(); super.onDestroy(); }

    /** Pages of the app stay in the app; any other link opens in the phone's own app for it. */
    private static class Client extends WebViewClient {
        private final Context ctx;
        Client(Context c) { ctx = c; }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, String url) {
            if (url.startsWith(HOME) || url.startsWith("file:///android_asset/")) return false;
            try { ctx.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (Exception ignored) { }
            return true;
        }

        /** Only when the site cannot be reached and nothing is stored yet (first launch without internet). */
        @Override
        public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
            if (request.isForMainFrame() && !request.getUrl().toString().startsWith("file:")) view.loadUrl(OFFLINE);
        }
    }
}
