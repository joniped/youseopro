package com.youseo.pro2;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ProcessLifecycleOwner;

public class AppOpenAdManager implements Application.ActivityLifecycleCallbacks, DefaultLifecycleObserver {

    private final Application application;
    private Activity currentActivity;
    private long lastAdShowTime = 0;
    private static final long COOLDOWN_MILLIS = 45000; // 45 seconds buffer

    public AppOpenAdManager(Application app) {
        this.application = app;
        this.application.registerActivityLifecycleCallbacks(this);
        ProcessLifecycleOwner.get().getLifecycle().addObserver(this);
    }

    @Override
    public void onStart(@NonNull LifecycleOwner owner) {
        showAdIfReady();
    }

    private void showAdIfReady() {
        long now = System.currentTimeMillis();
        if (now - lastAdShowTime < COOLDOWN_MILLIS) {
            return;
        }

        if (currentActivity != null && !currentActivity.isFinishing() && !currentActivity.isDestroyed()) {
            UnityAdsManager adsManager = UnityAdsManager.getInstance(application);

            if (adsManager.isInterstitialReady()) {
                adsManager.showInterstitial(currentActivity, () -> {
                    lastAdShowTime = System.currentTimeMillis();
                });
            } else {
                adsManager.loadInterstitial();
            }
        }
    }

    @Override
    public void onActivityStarted(@NonNull Activity activity) {
        this.currentActivity = activity;
    }

    @Override
    public void onActivityResumed(@NonNull Activity activity) {
        this.currentActivity = activity;
    }

    @Override
    public void onActivityStopped(@NonNull Activity activity) {
        if (this.currentActivity == activity) {
            this.currentActivity = null;
        }
    }

    @Override
    public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {}
    @Override
    public void onActivityPaused(@NonNull Activity activity) {}
    @Override
    public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle outState) {}
    @Override
    public void onActivityDestroyed(@NonNull Activity activity) {}
}
