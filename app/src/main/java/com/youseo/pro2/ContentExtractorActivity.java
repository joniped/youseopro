package com.youseo.pro2;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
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
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ContentExtractorActivity extends AppCompatActivity {

    private static final String API_KEY = "AIzaSyBQMYbvAbmY7mDTsJtU-oDiSnetDDYVdmw";

    private TextInputEditText etUrl;
    private LinearLayout layoutExtractedData;
    private ImageView ivThumbnail;
    private TextView tvTitle, tvTagsCount, tvNoTags, tvDescription;
    private ChipGroup chipGroupTags;

    private final List<String> extractedTagsList = new ArrayList<>();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            // 1. Edge-to-Edge Setup
            WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
            setContentView(R.layout.activity_content_extractor);

            // 2. Status Bar Appearance
            int statusBarColor = ContextCompat.getColor(this, android.R.color.transparent);
            getWindow().setStatusBarColor(statusBarColor);

            WindowInsetsControllerCompat insetsController =
                    new WindowInsetsControllerCompat(getWindow(), getWindow().getDecorView());
            insetsController.setAppearanceLightStatusBars(true);

            // 3. Initialize Views
            AppBarLayout appBarLayout = findViewById(R.id.appBarLayout);
            MaterialToolbar toolbar = findViewById(R.id.toolbar);
            etUrl = findViewById(R.id.etExtractUrl);
            layoutExtractedData = findViewById(R.id.layoutExtractedData);
            ivThumbnail = findViewById(R.id.ivExtractedThumbnail);
            tvTitle = findViewById(R.id.tvExtractedTitle);
            tvTagsCount = findViewById(R.id.tvTagsCount);
            tvNoTags = findViewById(R.id.tvNoTags);
            tvDescription = findViewById(R.id.tvExtractedDescription);
            chipGroupTags = findViewById(R.id.chipGroupExtractedTags);

            MaterialButton btnExtract = findViewById(R.id.btnExtractContent);
            MaterialButton btnCopyTitle = findViewById(R.id.btnCopyTitle);
            MaterialButton btnCopyTags = findViewById(R.id.btnCopyTags);
            MaterialButton btnCopyDescription = findViewById(R.id.btnCopyDescription);

            // 4. Top Status Bar Padding via Insets
            if (appBarLayout != null) {
                ViewCompat.setOnApplyWindowInsetsListener(appBarLayout, (view, windowInsets) -> {
                    int statusBarInset = windowInsets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
                    view.setPadding(0, statusBarInset, 0, 0);
                    return windowInsets;
                });
            }

            // 5. Back Navigation
            if (toolbar != null) {
                toolbar.setNavigationOnClickListener(v -> finish());
            }

            // 6. Extract Action with Unity Ads Interstitial (Show ONLY, No Preload)
            if (btnExtract != null) {
                btnExtract.setOnClickListener(v -> {
                    String url = etUrl != null && etUrl.getText() != null 
                            ? etUrl.getText().toString().trim() : "";
                    String videoId = extractVideoId(url);
                    if (videoId == null) {
                        Toast.makeText(this, "Please enter a valid YouTube link or video ID", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    UnityAdsManager.getInstance(this).showInterstitial(this, () -> extractMetadata(videoId));
                });
            }

            // 7. Copy Handlers
            if (btnCopyTitle != null) {
                btnCopyTitle.setOnClickListener(v -> copyToClipboard("Title", tvTitle.getText().toString()));
            }

            if (btnCopyTags != null) {
                btnCopyTags.setOnClickListener(v -> {
                    if (extractedTagsList.isEmpty()) {
                        Toast.makeText(this, "No tags to copy", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < extractedTagsList.size(); i++) {
                        sb.append(extractedTagsList.get(i));
                        if (i < extractedTagsList.size() - 1) sb.append(", ");
                    }
                    copyToClipboard("Tags", sb.toString());
                });
            }

            if (btnCopyDescription != null) {
                btnCopyDescription.setOnClickListener(v -> copyToClipboard("Description", tvDescription.getText().toString()));
            }

        } catch (Exception e) {
            Toast.makeText(this, "Initialization error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void extractMetadata(String videoId) {
        executor.execute(() -> {
            try {
                String apiUrl = "https://www.googleapis.com/youtube/v3/videos?part=snippet&id=" 
                        + videoId + "&key=" + API_KEY;
                HttpURLConnection conn = (HttpURLConnection) new URL(apiUrl).openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                reader.close();
                conn.disconnect();

                JSONObject json = new JSONObject(sb.toString());
                JSONArray items = json.optJSONArray("items");
                if (items == null || items.length() == 0) {
                    mainHandler.post(() -> Toast.makeText(this, "Video not found or is private", Toast.LENGTH_SHORT).show());
                    return;
                }

                JSONObject snippet = items.getJSONObject(0).getJSONObject("snippet");
                String title = snippet.getString("title");
                String desc = snippet.optString("description", "No description available.");
                JSONArray tags = snippet.optJSONArray("tags");

                List<String> currentTags = new ArrayList<>();
                if (tags != null) {
                    for (int i = 0; i < tags.length(); i++) {
                        currentTags.add(tags.getString(i));
                    }
                }

                // Download Preview Thumbnail
                String thumbUrl = "https://img.youtube.com/vi/" + videoId + "/hqdefault.jpg";
                Bitmap thumbBmp = null;
                try {
                    InputStream in = new URL(thumbUrl).openStream();
                    thumbBmp = BitmapFactory.decodeStream(in);
                    in.close();
                } catch (Exception ignored) {}

                final Bitmap finalThumb = thumbBmp;
                mainHandler.post(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        tvTitle.setText(title);
                        tvDescription.setText(desc);
                        if (finalThumb != null && ivThumbnail != null) {
                            ivThumbnail.setImageBitmap(finalThumb);
                        }

                        // Populate ChipGroup
                        extractedTagsList.clear();
                        extractedTagsList.addAll(currentTags);
                        chipGroupTags.removeAllViews();

                        if (currentTags.isEmpty()) {
                            tvTagsCount.setText("VIDEO TAGS (0)");
                            tvNoTags.setVisibility(View.VISIBLE);
                        } else {
                            tvTagsCount.setText("VIDEO TAGS (" + currentTags.size() + ")");
                            tvNoTags.setVisibility(View.GONE);
                            for (String tag : currentTags) {
                                Chip chip = new Chip(this);
                                chip.setText(tag);
                                chip.setCheckable(false);
                                chip.setOnClickListener(c -> copyToClipboard("Tag", tag));
                                chipGroupTags.addView(chip);
                            }
                        }

                        layoutExtractedData.setVisibility(View.VISIBLE);
                    }
                });

            } catch (Exception e) {
                mainHandler.post(() -> Toast.makeText(this, "Failed to extract metadata", Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void copyToClipboard(String label, String text) {
        if (text == null || text.trim().isEmpty()) return;
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText(label, text));
            Toast.makeText(this, label + " copied to clipboard!", Toast.LENGTH_SHORT).show();
        }
    }

    private String extractVideoId(String ytUrl) {
        if (ytUrl == null || ytUrl.trim().isEmpty()) return null;

        String cleanUrl = ytUrl.trim();

        if (cleanUrl.length() == 11 && cleanUrl.matches("^[a-zA-Z0-9_-]{11}$")) {
            return cleanUrl;
        }

        String regex = "(?:https?:\\/\\/)?(?:www\\.|m\\.)?(?:youtu\\.be\\/|youtube\\.com\\/(?:embed\\/|v\\/|shorts\\/|live\\/|watch\\?v=|watch\\?.+?&v=))([a-zA-Z0-9_-]{11})";
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(cleanUrl);

        if (matcher.find()) {
            return matcher.group(1);
        }

        return null;
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
