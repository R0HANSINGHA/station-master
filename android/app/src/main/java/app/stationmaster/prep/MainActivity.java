package app.stationmaster.prep;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/**
 * Opens the live Station Master site full screen. The site keeps itself up to date and, after the first
 * visit, works offline through its own service worker, so this app never needs reinstalling for a new version.
 * Progress is stored by the page (local storage) and survives updates.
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
        setContentView(web);
        web.loadUrl(HOME);
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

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
