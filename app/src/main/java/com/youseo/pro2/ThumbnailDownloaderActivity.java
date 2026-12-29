package com.youseo.pro2;

import android.app.DownloadManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ThumbnailDownloaderActivity extends AppCompatActivity {

    private TextInputEditText etVideoUrl;
    private MaterialCardView cardPreview;
    private ImageView ivPreview;

    private String currentVideoId = null;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            // 1. Edge-to-Edge Setup
            WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
            setContentView(R.layout.activity_thumbnail_downloader);

            // 2. Status Bar Styling
            int statusBarColor = ContextCompat.getColor(this, android.R.color.transparent);
            getWindow().setStatusBarColor(statusBarColor);

            WindowInsetsControllerCompat insetsController =
                    new WindowInsetsControllerCompat(getWindow(), getWindow().getDecorView());
            insetsController.setAppearanceLightStatusBars(true);

            // 3. Initialize Views
            AppBarLayout appBarLayout = findViewById(R.id.appBarLayout);
            MaterialToolbar toolbar = findViewById(R.id.toolbar);
            etVideoUrl = findViewById(R.id.etVideoUrl);
            cardPreview = findViewById(R.id.cardPreview);
            ivPreview = findViewById(R.id.ivThumbnailPreview);

            MaterialButton btnFetch = findViewById(R.id.btnFetchThumbnail);
            MaterialButton btnDownloadHd = findViewById(R.id.btnDownloadHd);
            MaterialButton btnDownloadMax = findViewById(R.id.btnDownloadMax);

            // 4. Handle System Insets
            if (appBarLayout != null) {
                ViewCompat.setOnApplyWindowInsetsListener(appBarLayout, (view, windowInsets) -> {
                    int statusBarInset = windowInsets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
                    view.setPadding(0, statusBarInset, 0, 0);
                    return windowInsets;
                });
            }

            // 5. Navigation Click
            if (toolbar != null) {
                toolbar.setNavigationOnClickListener(v -> finish());
            }

            // 6. Fetch Thumbnail Button (Interstitial - Show ONLY)
            if (btnFetch != null) {
                btnFetch.setOnClickListener(v -> {
                    String url = etVideoUrl != null && etVideoUrl.getText() != null 
                            ? etVideoUrl.getText().toString().trim() : "";
                    currentVideoId = extractVideoId(url);
                    if (currentVideoId == null) {
                        Toast.makeText(this, "Please enter a valid YouTube URL", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    UnityAdsManager.getInstance(this).showInterstitial(this, () -> {
                        loadThumbnailPreview("https://img.youtube.com/vi/" + currentVideoId + "/hqdefault.jpg");
                    });
                });
            }

            // 7. Standard HD Download Button (Interstitial - Show ONLY)
            if (btnDownloadHd != null) {
                btnDownloadHd.setOnClickListener(v -> {
                    if (currentVideoId == null) {
                        Toast.makeText(this, "Please fetch a thumbnail first", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    UnityAdsManager.getInstance(this).showInterstitial(this, () -> {
                        downloadImage("https://img.youtube.com/vi/" + currentVideoId + "/hqdefault.jpg",
                                "thumb_hq_" + currentVideoId + ".jpg");
                    });
                });
            }

            // 8. Premium MaxRes (4K/HD) Download Button (Rewarded - Show ONLY)
            if (btnDownloadMax != null) {
                btnDownloadMax.setOnClickListener(v -> {
                    if (currentVideoId == null) {
                        Toast.makeText(this, "Please fetch a thumbnail first", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    UnityAdsManager.getInstance(this).showRewarded(this, new UnityAdsManager.RewardListener() {
                        @Override
                        public void onUserRewarded() {
                            downloadImage("https://img.youtube.com/vi/" + currentVideoId + "/maxresdefault.jpg",
                                    "thumb_max_" + currentVideoId + ".jpg");
                        }

                        @Override
                        public void onAdFailed() {
                            Toast.makeText(ThumbnailDownloaderActivity.this, "Ad skipped or failed to load", Toast.LENGTH_SHORT).show();
                        }
                    });
                });
            }

        } catch (Exception e) {
            Toast.makeText(this, "Error initializing page: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void loadThumbnailPreview(String thumbUrl) {
        executor.execute(() -> {
            try {
                URL url = new URL(thumbUrl);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                conn.setDoInput(true);
                conn.connect();

                InputStream in = conn.getInputStream();
                Bitmap bmp = BitmapFactory.decodeStream(in);
                in.close();
                conn.disconnect();

                if (bmp != null) {
                    mainHandler.post(() -> {
                        if (!isFinishing() && !isDestroyed()) {
                            if (ivPreview != null) ivPreview.setImageBitmap(bmp);
                            if (cardPreview != null) cardPreview.setVisibility(View.VISIBLE);
                        }
                    });
                } else {
                    mainHandler.post(() -> Toast.makeText(this, "Could not decode thumbnail image", Toast.LENGTH_SHORT).show());
                }
            } catch (Exception e) {
                mainHandler.post(() -> Toast.makeText(this, "Failed to load thumbnail preview", Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void downloadImage(String url, String filename) {
        if (currentVideoId == null) return;
        try {
            Uri downloadUri = Uri.parse(url);
            DownloadManager.Request req = new DownloadManager.Request(downloadUri);
            req.setAllowedNetworkTypes(DownloadManager.Request.NETWORK_WIFI | DownloadManager.Request.NETWORK_MOBILE);
            req.setAllowedOverRoaming(true);
            req.setTitle("Downloading YouTube Thumbnail");
            req.setDescription("Saving " + filename);
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, filename);

            DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm != null) {
                dm.enqueue(req);
                Toast.makeText(this, "Download started to Downloads folder", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "Download error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private String extractVideoId(String ytUrl) {
        if (ytUrl == null || ytUrl.trim().isEmpty()) return null;
        String pattern = "^(?:https?:\\/\\/)?(?:www\\.|m\\.)?(?:youtu\\.be\\/|youtube\\.com\\/(?:embed\\/|v\\/|watch\\?v=|watch\\?.+&v=))([\\w-]{11})(?:\\S+)?$";
        Pattern p = Pattern.compile(pattern);
        Matcher m = p.matcher(ytUrl.trim());
        if (m.find()) return m.group(1);
        if (ytUrl.trim().length() == 11 && !ytUrl.contains("/")) return ytUrl.trim();
        return null;
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
