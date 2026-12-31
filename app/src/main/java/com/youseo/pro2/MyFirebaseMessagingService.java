package com.youseo.pro2;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Build;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import com.google.firebase.FirebaseApp;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Map;

public class MyFirebaseMessagingService extends FirebaseMessagingService {

    private static final String TAG = "FCM_Service";
    
    // Match the exact channel ID established in MainActivity
    private static final String CHANNEL_ID = MainActivity.NOTIFICATION_CHANNEL_ID;
    private static final String CHANNEL_NAME = "YouSEO Announcements";

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        Log.d(TAG, "New FCM Token generated: " + token);
        // Ensure refreshed tokens immediately resubscribe to the broadcast topic
        if (!FirebaseApp.getApps(this).isEmpty()) {
            FirebaseMessaging.getInstance().subscribeToTopic("all_users");
        }
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);

        String title = null;
        String message = null;
        String targetScreen = null;
        String imageUrl = null;

        // 1. Read from Data payload (Dispatched from Cloudflare Worker)
        Map<String, String> data = remoteMessage.getData();
        if (data != null && !data.isEmpty()) {
            title = data.get("title");
            message = data.get("message");
            targetScreen = data.get("target_screen");
            imageUrl = data.get("image_url");
        }

        // 2. Fallback to notification block if data fields are null
        if (remoteMessage.getNotification() != null) {
            if (title == null || title.isEmpty()) {
                title = remoteMessage.getNotification().getTitle();
            }
            if (message == null || message.isEmpty()) {
                message = remoteMessage.getNotification().getBody();
            }
            if (imageUrl == null && remoteMessage.getNotification().getImageUrl() != null) {
                imageUrl = remoteMessage.getNotification().getImageUrl().toString();
            }
        }

        // 3. Fallback defaults if still empty
        if (title == null || title.isEmpty()) {
            title = "YouSeo Pro Alert";
        }
        if (message == null || message.isEmpty()) {
            message = "Tap to open";
        }

        showNotification(title, message, targetScreen, imageUrl);
    }

    private void showNotification(String title, String message, String targetScreen, String imageUrl) {
        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        // Create or verify the notification channel for Android 8.0+ (API 26+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.enableVibration(true);
            channel.enableLights(true);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }

        // Resolve destination activity
        Class<?> destinationActivity = resolveTargetActivity(targetScreen);

        Intent intent = new Intent(this, destinationActivity);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                (int) System.currentTimeMillis(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.tech)
                .setContentTitle(title)
                .setContentText(message)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent);

        // Attach image banner if provided
        if (imageUrl != null && !imageUrl.trim().isEmpty()) {
            Bitmap bitmap = getBitmapFromUrl(imageUrl.trim());
            if (bitmap != null) {
                builder.setLargeIcon(bitmap);
                builder.setStyle(new NotificationCompat.BigPictureStyle()
                        .bigPicture(bitmap)
                        .bigLargeIcon((Bitmap) null));
            }
        }

        if (manager != null) {
            manager.notify((int) System.currentTimeMillis(), builder.build());
        }
    }

    private Bitmap getBitmapFromUrl(String stringUrl) {
        try {
            URL url = new URL(stringUrl);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setDoInput(true);
            connection.setConnectTimeout(6000);
            connection.setReadTimeout(6000);
            connection.connect();
            InputStream input = connection.getInputStream();
            return BitmapFactory.decodeStream(input);
        } catch (Exception e) {
            return null;
        }
    }

    private Class<?> resolveTargetActivity(String target) {
        if (target == null) return MainActivity.class;

        switch (target.toLowerCase()) {
            case "tag_generator":
                return TagGeneratorActivity.class;
            case "trending_video":
                return TrendingVideoActivity.class;
            case "thumbnail_downloader":
                return ThumbnailDownloaderActivity.class;
            case "keyword_research":
                return KeywordResearchActivity.class;
            case "channel_details":
                return ChannelDetailsActivity.class;
            case "content_generator":
                return ContentGeneratorActivity.class;
            case "content_extractor":
                return ContentExtractorActivity.class;
            case "rank_checker":
                return RankCheckerActivity.class;
            default:
                return MainActivity.class;
        }
    }
}
