package com.youseo.pro2;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.FirebaseApp;
import com.google.firebase.messaging.FirebaseMessaging;

public class MainActivity extends AppCompatActivity {

    public static final String NOTIFICATION_CHANNEL_ID = "youseo_pro_channel";

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (!isGranted) {
                    Toast.makeText(this, "Enable notifications in settings to receive updates", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 1. Configure white status bar with dark system icons
        getWindow().setStatusBarColor(Color.WHITE);
        WindowInsetsControllerCompat insetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        insetsController.setAppearanceLightStatusBars(true);

        setContentView(R.layout.activity_main);

        // 2. Create the Android 8.0+ Notification Channel (Mandatory for notifications to display)
        createNotificationChannel();

        // 3. Request Notification Permission on Android 13+ (API 33+)
        requestNotificationPermission();

        // 4. Subscribe to global notification topic with confirmation
        subscribeToNotificationTopic();

        // 5. Setup RankMyTube Banner Click Handling
        setupRankMyTubeBanner();

        // 6. Load primary ToolsFragment into container
        if (savedInstanceState == null) {
            loadFragment(new ToolsFragment());
        }

        // 7. Initialize Unity Ads SDK and preload placements
        UnityAdsManager.getInstance(this).initialize(() -> {
            UnityAdsManager.getInstance(this).loadInterstitial();
            UnityAdsManager.getInstance(this).loadRewarded();
        });

        // 8. Check for in-app updates via Cloudflare Worker
        UpdateManager.checkForUpdates(this);
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "YouSEO Announcements";
            String description = "Updates and trending keyword notifications";
            int importance = NotificationManager.IMPORTANCE_HIGH;

            NotificationChannel channel = new NotificationChannel(NOTIFICATION_CHANNEL_ID, name, importance);
            channel.setDescription(description);
            channel.enableLights(true);
            channel.enableVibration(true);

            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }

    private void subscribeToNotificationTopic() {
        if (FirebaseApp.getApps(this).isEmpty()) {
            Log.w("FCM", "Firebase not configured (missing google-services.json); skipping topic subscription");
            return;
        }
        FirebaseMessaging.getInstance().subscribeToTopic("all_users")
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Log.d("FCM", "Subscribed to all_users topic successfully");
                    } else {
                        Log.e("FCM", "Failed to subscribe to topic", task.getException());
                    }
                });
    }

    private void setupRankMyTubeBanner() {
        MaterialCardView bannerCard = findViewById(R.id.bannerRankMyTube);
        MaterialButton btnInstall = findViewById(R.id.btnInstallNow);

        View.OnClickListener clickListener = v -> openRankMyTubeStorePage();

        if (bannerCard != null) {
            bannerCard.setOnClickListener(clickListener);
        }
        if (btnInstall != null) {
            btnInstall.setOnClickListener(clickListener);
        }
    }

    private void openRankMyTubeStorePage() {
        String appPackageName = "com.rank.mytube.app1";
        try {
            Intent marketIntent = new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + appPackageName));
            marketIntent.setPackage("com.android.vending");
            startActivity(marketIntent);
        } catch (ActivityNotFoundException e) {
            Intent webIntent = new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=" + appPackageName));
            startActivity(webIntent);
        }
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }

    private void loadFragment(Fragment fragment) {
        FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
        transaction.replace(R.id.fragmentContainer, fragment);
        transaction.commit();
    }
}
 