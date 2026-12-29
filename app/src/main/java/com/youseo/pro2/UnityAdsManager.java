package com.youseo.pro2;

import android.app.Activity;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.unity3d.ads.InitializationConfiguration;
import com.unity3d.ads.InitializationListener;
import com.unity3d.ads.InterstitialAd;
import com.unity3d.ads.InterstitialShowListener;
import com.unity3d.ads.LoadConfiguration;
import com.unity3d.ads.LoadListener;
import com.unity3d.ads.RewardedAd;
import com.unity3d.ads.RewardedShowListener;
import com.unity3d.ads.ShowConfiguration;
import com.unity3d.ads.ShowFinishState;
import com.unity3d.ads.UnityAds;
import com.unity3d.ads.UnityAdsError;

public class UnityAdsManager {

    private static final String TAG = "UnityAdsManager";

    // =========================================================
    // CONFIGURATION & PLACEMENT IDs
    // =========================================================
    private static final String GAME_ID = "6080143";
    private static final boolean TEST_MODE = false;

    // Verify placement names match your Unity Cloud Dashboard exactly
    private static final String INTERSTITIAL_PLACEMENT = "interstial";
    private static final String REWARDED_PLACEMENT = "rewarded";

    // =========================================================
    // SINGLETON INSTANCE
    // =========================================================
    private static volatile UnityAdsManager instance;
    private final Context context;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private InterstitialAd interstitialAd;
    private RewardedAd rewardedAd;

    private boolean isInterstitialLoading = false;
    private boolean isRewardedLoading = false;

    public interface RewardListener {
        void onUserRewarded();
        void onAdFailed();
    }

    public interface InitListener {
        void onInitialized();
    }

    private UnityAdsManager(Context context) {
        this.context = context.getApplicationContext();
    }

    public static UnityAdsManager getInstance(Context context) {
        if (instance == null) {
            synchronized (UnityAdsManager.class) {
                if (instance == null) {
                    instance = new UnityAdsManager(context);
                }
            }
        }
        return instance;
    }

    // =========================================================
    // INITIALIZATION
    // =========================================================
    public void initialize(InitListener listener) {
        if (UnityAds.isInitialized()) {
            warmUpPlacements();
            if (listener != null) listener.onInitialized();
            return;
        }

        InitializationConfiguration config = new InitializationConfiguration.Builder(GAME_ID)
                .withTestMode(TEST_MODE)
                .build();

        UnityAds.initialize(config, new InitializationListener() {
            @Override
            public void onInitializationComplete(UnityAdsError error) {
                if (error == null) {
                    Log.d(TAG, "Unity Ads initialized successfully.");
                    warmUpPlacements();
                    if (listener != null) listener.onInitialized();
                } else {
                    Log.e(TAG, "Initialization failed: " + getErrorMessage(error));
                }
            }
        });
    }

    private void warmUpPlacements() {
        loadInterstitial();
        loadRewarded();
    }

    // =========================================================
    // INTERSTITIAL ADS
    // =========================================================
    public void loadInterstitial() {
        if (!UnityAds.isInitialized() || isInterstitialLoading || interstitialAd != null) {
            return;
        }

        isInterstitialLoading = true;
        LoadConfiguration config = new LoadConfiguration.Builder(INTERSTITIAL_PLACEMENT).build();

        InterstitialAd.load(config, new LoadListener<InterstitialAd>() {
            @Override
            public void onAdLoaded(InterstitialAd ad, UnityAdsError error) {
                isInterstitialLoading = false;
                if (ad != null && error == null) {
                    Log.d(TAG, "Interstitial buffered and ready.");
                    interstitialAd = ad;
                    ad.setOnAdExpired(expiredAd -> {
                        // Just clear reference; DO NOT spam another request until needed
                        interstitialAd = null;
                    });
                } else {
                    interstitialAd = null;
                    Log.e(TAG, "Interstitial load error: " + getErrorMessage(error));
                }
            }
        });
    }

    public boolean isInterstitialReady() {
        return interstitialAd != null;
    }

    public void showInterstitial(Activity activity, Runnable onCompleteAction) {
        if (interstitialAd == null) {
            // Not ready: run the action immediately so user isn't delayed
            if (onCompleteAction != null) onCompleteAction.run();
            loadInterstitial(); // Load one for the NEXT attempt
            return;
        }

        ShowConfiguration showConfig = new ShowConfiguration.Builder().build();

        interstitialAd.show(activity, showConfig, new InterstitialShowListener() {
            @Override
            public void onStarted(InterstitialAd ad) {}

            @Override
            public void onClicked(InterstitialAd ad) {}

            @Override
            public void onCompleted(InterstitialAd ad, ShowFinishState state) {
                interstitialAd = null;
                if (onCompleteAction != null) onCompleteAction.run();
                // Preload lazily with a delay so it doesn't waste bandwidth during screen transitions
                mainHandler.postDelayed(UnityAdsManager.this::loadInterstitial, 3000);
            }

            @Override
            public void onFailed(InterstitialAd ad, UnityAdsError error) {
                Log.e(TAG, "Interstitial show failed: " + getErrorMessage(error));
                interstitialAd = null;
                if (onCompleteAction != null) onCompleteAction.run();
            }
        });
    }

    // =========================================================
    // REWARDED ADS
    // =========================================================
    public void loadRewarded() {
        if (!UnityAds.isInitialized() || isRewardedLoading || rewardedAd != null) {
            return;
        }

        isRewardedLoading = true;
        LoadConfiguration config = new LoadConfiguration.Builder(REWARDED_PLACEMENT).build();

        RewardedAd.load(config, new LoadListener<RewardedAd>() {
            @Override
            public void onAdLoaded(RewardedAd ad, UnityAdsError error) {
                isRewardedLoading = false;
                if (ad != null && error == null) {
                    Log.d(TAG, "Rewarded ad buffered and ready.");
                    rewardedAd = ad;
                    ad.setOnAdExpired(expiredAd -> {
                        rewardedAd = null;
                    });
                } else {
                    rewardedAd = null;
                    Log.e(TAG, "Rewarded load error: " + getErrorMessage(error));
                }
            }
        });
    }

    public boolean isRewardedReady() {
        return rewardedAd != null;
    }

    public void showRewarded(Activity activity, RewardListener listener) {
        if (rewardedAd == null) {
            loadRewarded();
            if (listener != null) listener.onAdFailed();
            return;
        }

        ShowConfiguration showConfig = new ShowConfiguration.Builder().build();

        rewardedAd.show(activity, showConfig, new RewardedShowListener() {
            private boolean earnedReward = false;

            @Override
            public void onStarted(RewardedAd ad) {}

            @Override
            public void onClicked(RewardedAd ad) {}

            @Override
            public void onRewarded(RewardedAd ad) {
                earnedReward = true;
                if (listener != null) listener.onUserRewarded();
            }

            @Override
            public void onCompleted(RewardedAd ad, ShowFinishState state) {
                rewardedAd = null;
                if (!earnedReward && listener != null) {
                    listener.onAdFailed();
                }
                mainHandler.postDelayed(UnityAdsManager.this::loadRewarded, 3000);
            }

            @Override
            public void onFailed(RewardedAd ad, UnityAdsError error) {
                Log.e(TAG, "Rewarded show failed: " + getErrorMessage(error));
                rewardedAd = null;
                if (listener != null) listener.onAdFailed();
            }
        });
    }

    private String getErrorMessage(UnityAdsError error) {
        return error != null ? error.getMessage() : "Unknown error";
    }
}
