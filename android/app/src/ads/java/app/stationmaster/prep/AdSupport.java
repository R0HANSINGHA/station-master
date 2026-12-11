package app.stationmaster.prep;

import android.app.Activity;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.widget.FrameLayout;

import com.google.android.gms.ads.AdListener;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;

/**
 * One Google AdMob banner at the bottom of the Play Store version (and the ads preview app).
 * The page decides when ads may show: it calls StationAds.setAllowed(false) on test, practice and CBAT screens,
 * so a banner never sits next to a question you are answering. The space stays empty until an ad has loaded.
 */
final class AdSupport {
    private static Activity act;
    private static FrameLayout slot;
    private static AdView banner;
    private static boolean ready, wanted, loaded, paused;

    private AdSupport() { }

    static void attach(final Activity a, FrameLayout container, WebView web) {
        act = a;
        slot = container;
        int pad = (int) (4 * a.getResources().getDisplayMetrics().density);
        slot.setPadding(0, pad, 0, pad);
        web.addJavascriptInterface(new Bridge(), "StationAds");
        new Thread(() -> MobileAds.initialize(a, status -> a.runOnUiThread(() -> { ready = true; refresh(); }))).start();
    }

    static void onPause() { paused = true; if (banner != null) banner.pause(); show(); }
    static void onResume() { paused = false; refresh(); }
    static void onDestroy() {
        if (banner != null) { banner.destroy(); banner = null; }
        loaded = false; ready = false; slot = null; act = null;
    }

    private static void refresh() {
        if (act == null || slot == null || !ready) return;
        if (wanted && !paused) {
            if (banner == null) build();
            else banner.resume();
        } else if (banner != null) {
            banner.pause();
        }
        show();
    }

    private static void build() {
        banner = new AdView(act);
        banner.setAdUnitId(BuildConfig.ADMOB_BANNER);
        DisplayMetrics dm = act.getResources().getDisplayMetrics();
        int widthDp = Math.max(320, (int) (dm.widthPixels / dm.density));
        banner.setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(act, widthDp));
        banner.setAdListener(new AdListener() {
            @Override public void onAdLoaded() { loaded = true; show(); }
            @Override public void onAdFailedToLoad(LoadAdError error) { loaded = false; show(); }
        });
        slot.addView(banner, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));
        banner.loadAd(new AdRequest.Builder().build());
    }

    private static void show() {
        if (slot == null) return;
        slot.setVisibility(wanted && !paused && loaded ? View.VISIBLE : View.GONE);
    }

    /** Called by the page (window.StationAds). It can only show or hide the banner. */
    static final class Bridge {
        @JavascriptInterface
        public void setAllowed(final boolean allowed) {
            final Activity a = act;
            if (a == null) return;
            a.runOnUiThread(() -> { wanted = allowed; refresh(); });
        }
    }
}
