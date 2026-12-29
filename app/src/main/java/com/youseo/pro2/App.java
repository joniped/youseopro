package com.youseo.pro2;

import android.app.Application;

public class App extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        // 1. Initialize Unity Ads using your manager's exact method
        UnityAdsManager.getInstance(this).initialize(null);

        // 2. Initialize App-Open lifecycle manager
        new AppOpenAdManager(this);
    }
}
