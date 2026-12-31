package com.youseo.pro2;

import android.content.Context;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.firebase.FirebaseApp;
import com.google.firebase.analytics.FirebaseAnalytics;

public class AnalyticsManager {

    private static volatile AnalyticsManager instance;
    @Nullable
    private final FirebaseAnalytics firebaseAnalytics;

    private AnalyticsManager(@NonNull Context context) {
        Context appContext = context.getApplicationContext();
        this.firebaseAnalytics = FirebaseApp.getApps(appContext).isEmpty()
                ? null
                : FirebaseAnalytics.getInstance(appContext);
    }

    public static AnalyticsManager getInstance(@NonNull Context context) {
        if (instance == null) {
            synchronized (AnalyticsManager.class) {
                if (instance == null) {
                    instance = new AnalyticsManager(context);
                }
            }
        }
        return instance;
    }

    // =========================================================
    // SCREEN & NAVIGATION
    // =========================================================

    /**
     * Log screen views for activities or fragments.
     */
    public void logScreenView(@NonNull String screenName, @NonNull String screenClass) {
        if (firebaseAnalytics == null) return;
        Bundle bundle = new Bundle();
        bundle.putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName);
        bundle.putString(FirebaseAnalytics.Param.SCREEN_CLASS, screenClass);
        firebaseAnalytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle);
    }

    // =========================================================
    // TOOLS & ACTIONS
    // =========================================================

    /**
     * Log whenever a tool is opened or an action is triggered.
     * Example: logToolUsed("ThumbnailDownloader", "preview_fetched");
     */
    public void logToolUsed(@NonNull String toolName, @Nullable String actionDetail) {
        if (firebaseAnalytics == null) return;
        Bundle bundle = new Bundle();
        bundle.putString("tool_name", toolName);
        if (actionDetail != null && !actionDetail.trim().isEmpty()) {
            bundle.putString("action_detail", actionDetail.trim());
        }
        firebaseAnalytics.logEvent("tool_used", bundle);
    }

    /**
     * Log searches (e.g., in Tag Generator, Keyword Research, Channel Details).
     */
    public void logSearch(@NonNull String query, @NonNull String category) {
        if (firebaseAnalytics == null) return;
        Bundle bundle = new Bundle();
        bundle.putString(FirebaseAnalytics.Param.SEARCH_TERM, query);
        bundle.putString(FirebaseAnalytics.Param.CONTENT_TYPE, category);
        firebaseAnalytics.logEvent(FirebaseAnalytics.Event.SEARCH, bundle);
    }

    /**
     * Log thumbnail downloads (HD vs MaxRes).
     */
    public void logThumbnailDownload(@NonNull String quality, @NonNull String videoId) {
        if (firebaseAnalytics == null) return;
        Bundle bundle = new Bundle();
        bundle.putString("quality", quality);
        bundle.putString("video_id", videoId);
        firebaseAnalytics.logEvent("thumbnail_download", bundle);
    }

    /**
     * Log AI Content Generation outputs.
     */
    public void logAiGeneration(@NonNull String formatType, boolean isSuccess) {
        if (firebaseAnalytics == null) return;
        Bundle bundle = new Bundle();
        bundle.putString("format_type", formatType);
        bundle.putBoolean("is_success", isSuccess);
        firebaseAnalytics.logEvent("ai_generation", bundle);
    }

    /**
     * Log Rank Checker queries.
     */
    public void logRankCheck(@NonNull String keyword, int rankFound) {
        if (firebaseAnalytics == null) return;
        Bundle bundle = new Bundle();
        bundle.putString("keyword", keyword);
        bundle.putInt("rank_position", rankFound);
        bundle.putBoolean("is_top_50", rankFound != -1);
        firebaseAnalytics.logEvent("rank_check", bundle);
    }

    // =========================================================
    // AD TELEMETRY (UNITY ADS)
    // =========================================================

    /**
     * Track full-screen ad impressions and completions.
     */
    public void logAdImpression(@NonNull String adType, @NonNull String placementId) {
        if (firebaseAnalytics == null) return;
        Bundle bundle = new Bundle();
        bundle.putString("ad_type", adType);
        bundle.putString("placement_id", placementId);
        firebaseAnalytics.logEvent("ad_impression", bundle);
    }

    /**
     * Track rewarded video completions.
     */
    public void logAdRewardEarned(@NonNull String placementId) {
        if (firebaseAnalytics == null) return;
        Bundle bundle = new Bundle();
        bundle.putString("placement_id", placementId);
        firebaseAnalytics.logEvent("ad_reward_earned", bundle);
    }

    /**
     * Track ad load or show errors.
     */
    public void logAdFailure(@NonNull String adType, @NonNull String placementId, @NonNull String errorReason) {
        if (firebaseAnalytics == null) return;
        Bundle bundle = new Bundle();
        bundle.putString("ad_type", adType);
        bundle.putString("placement_id", placementId);
        bundle.putString("error_reason", errorReason);
        firebaseAnalytics.logEvent("ad_failed", bundle);
    }
}
