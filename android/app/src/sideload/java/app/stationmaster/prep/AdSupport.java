package app.stationmaster.prep;

import android.app.Activity;
import android.webkit.WebView;
import android.widget.FrameLayout;

/** The sideload APK never shows ads, so everything here does nothing. The Play version has its own AdSupport. */
final class AdSupport {
    private AdSupport() { }
    static void attach(Activity activity, FrameLayout slot, WebView web) { }
    static void onPause() { }
    static void onResume() { }
    static void onDestroy() { }
}
