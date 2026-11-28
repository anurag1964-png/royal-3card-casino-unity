package com.playzone.royal3card;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.appcompat.app.AppCompatActivity;

import com.unity3d.ads.IUnityAdsInitializationListener;
import com.unity3d.ads.IUnityAdsLoadListener;
import com.unity3d.ads.IUnityAdsShowListener;
import com.unity3d.ads.UnityAds;
import com.unity3d.ads.UnityAdsShowOptions;

public class MainActivity extends AppCompatActivity {

    private static final String UNITY_GAME_ID = "800438848";
    private static final String REWARDED_PLACEMENT = "BP_Rewarded_Android";
    private static final boolean TEST_MODE = false;

    private WebView webView;
    private boolean adLoaded = false;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        );
        hideSystemUI();

        webView = new WebView(this);
        setContentView(webView);

        WebSettings ws = webView.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setAllowFileAccess(true);
        ws.setAllowFileAccessFromFileURLs(true);
        ws.setMediaPlaybackRequiresUserGesture(false);
        ws.setUseWideViewPort(true);
        ws.setLoadWithOverviewMode(true);

        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient());
        webView.addJavascriptInterface(new UnityBridge(), "AndroidUnity");

        webView.loadUrl("file:///android_asset/index.html");

        initUnityAds();
    }

    private void initUnityAds() {
        UnityAds.initialize(getApplicationContext(), UNITY_GAME_ID, TEST_MODE, new IUnityAdsInitializationListener() {
            @Override
            public void onInitializationComplete() {
                loadRewardedAd();
            }

            @Override
            public void onInitializationFailed(UnityAds.UnityAdsInitializationError error, String message) {
                adLoaded = false;
            }
        });
    }

    private void loadRewardedAd() {
        UnityAds.load(REWARDED_PLACEMENT, new IUnityAdsLoadListener() {
            @Override
            public void onUnityAdsAdLoaded(String placementId) {
                adLoaded = true;
            }

            @Override
            public void onUnityAdsFailedToLoad(String placementId, UnityAds.UnityAdsLoadError error, String message) {
                adLoaded = false;
            }
        });
    }

    public class UnityBridge {
        @JavascriptInterface
        public void showRewardedAd(final String placementId) {
            final String targetPlacement = (placementId != null && !placementId.isEmpty()) ? placementId : REWARDED_PLACEMENT;
            runOnUiThread(() -> {
                if (!adLoaded) {
                    loadRewardedAd();
                    evalJs("window.onUnityAdClosed && window.onUnityAdClosed('Ad is loading, please try again in a few seconds.')");
                    return;
                }
                evalJs("window.onUnityAdStart && window.onUnityAdStart()");
                UnityAds.show(MainActivity.this, targetPlacement, new UnityAdsShowOptions(), new IUnityAdsShowListener() {
                    @Override
                    public void onUnityAdsShowFailure(String pId, UnityAds.UnityAdsShowError error, String message) {
                        adLoaded = false;
                        loadRewardedAd();
                        evalJs("window.onUnityAdClosed && window.onUnityAdClosed('Ad unavailable right now.')");
                    }

                    @Override
                    public void onUnityAdsShowStart(String pId) {
                        adLoaded = false;
                    }

                    @Override
                    public void onUnityAdsShowClick(String pId) {}

                    @Override
                    public void onUnityAdsShowComplete(String pId, UnityAds.UnityAdsShowCompletionState state) {
                        adLoaded = false;
                        loadRewardedAd();
                        if (state == UnityAds.UnityAdsShowCompletionState.COMPLETED) {
                            evalJs("window.onUnityAdRewarded && window.onUnityAdRewarded()");
                        } else {
                            evalJs("window.onUnityAdClosed && window.onUnityAdClosed('Ad skipped. 0 chips awarded.')");
                        }
                    }
                });
            });
        }
    }

    private void evalJs(final String script) {
        runOnUiThread(() -> {
            if (webView != null) {
                webView.evaluateJavascript(script, null);
            }
        });
    }

    private void hideSystemUI() {
        View decorView = getWindow().getDecorView();
        decorView.setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            | View.SYSTEM_UI_FLAG_FULLSCREEN
            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        );
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemUI();
    }

    @Override
    public void onBackPressed() {
    }
}
