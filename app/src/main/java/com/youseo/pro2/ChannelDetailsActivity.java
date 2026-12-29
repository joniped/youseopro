package com.youseo.pro2;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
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
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ChannelDetailsActivity extends AppCompatActivity {

    private static final String API_KEY = "AIzaSyBQMYbvAbmY7mDTsJtU-oDiSnetDDYVdmw";

    private TextInputEditText etQuery;
    private MaterialCardView cardInfo;
    private ImageView ivAvatar;
    private TextView tvTitle, tvHandle, tvMonetizationBadge, tvChannelId;
    private TextView tvSubscribers, tvTotalVideos, tvTotalViews;
    private TextView tvCountry, tvJoinedDate, tvDesc;
    private View btnCopyChannelId;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            // 1. Edge-to-Edge and Clean Status Bar
            WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
            setContentView(R.layout.activity_channel_details);

            int statusBarColor = ContextCompat.getColor(this, android.R.color.transparent);
            getWindow().setStatusBarColor(statusBarColor);

            WindowInsetsControllerCompat insetsController =
                    new WindowInsetsControllerCompat(getWindow(), getWindow().getDecorView());
            insetsController.setAppearanceLightStatusBars(true);

            // 2. Initialize Views
            AppBarLayout appBarLayout = findViewById(R.id.appBarLayout);
            MaterialToolbar toolbar = findViewById(R.id.toolbar);
            etQuery = findViewById(R.id.etChannelQuery);
            cardInfo = findViewById(R.id.cardChannelInfo);
            ivAvatar = findViewById(R.id.ivChannelAvatar);
            tvTitle = findViewById(R.id.tvChannelTitle);
            tvHandle = findViewById(R.id.tvChannelHandle);
            tvMonetizationBadge = findViewById(R.id.tvMonetizationBadge);
            tvChannelId = findViewById(R.id.tvChannelId);
            tvSubscribers = findViewById(R.id.tvSubscribers);
            tvTotalVideos = findViewById(R.id.tvTotalVideos);
            tvTotalViews = findViewById(R.id.tvTotalViews);
            tvCountry = findViewById(R.id.tvCountry);
            tvJoinedDate = findViewById(R.id.tvJoinedDate);
            tvDesc = findViewById(R.id.tvChannelDescription);
            btnCopyChannelId = findViewById(R.id.btnCopyChannelId);
            MaterialButton btnSearch = findViewById(R.id.btnSearchChannel);

            // 3. Status Bar System Insets
            if (appBarLayout != null) {
                ViewCompat.setOnApplyWindowInsetsListener(appBarLayout, (view, windowInsets) -> {
                    int statusBarInset = windowInsets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
                    view.setPadding(0, statusBarInset, 0, 0);
                    return windowInsets;
                });
            }

            // 4. Back Navigation
            if (toolbar != null) {
                toolbar.setNavigationOnClickListener(v -> finish());
            }

            // 5. Copy Channel ID
            if (btnCopyChannelId != null) {
                btnCopyChannelId.setOnClickListener(v -> {
                    String id = tvChannelId.getText().toString();
                    if (!id.isEmpty()) {
                        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                        cm.setPrimaryClip(ClipData.newPlainText("Channel ID", id));
                        Toast.makeText(this, "Channel ID copied!", Toast.LENGTH_SHORT).show();
                    }
                });
            }

            // 6. Search Action with Unity Ads Interstitial (Show ONLY, No Preload)
            if (btnSearch != null) {
                btnSearch.setOnClickListener(v -> {
                    String q = etQuery != null && etQuery.getText() != null 
                            ? etQuery.getText().toString().trim() : "";
                    if (q.isEmpty()) {
                        Toast.makeText(this, "Enter channel handle, name, or ID", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    UnityAdsManager.getInstance(this).showInterstitial(this, () -> resolveAndFetchChannel(q));
                });
            }

        } catch (Exception e) {
            Toast.makeText(this, "Failed to initialize: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    /**
     * Resolves the query whether it's a full URL, @handle, channel ID, or regular search term.
     */
    private void resolveAndFetchChannel(String rawQuery) {
        executor.execute(() -> {
            try {
                JSONObject targetChannelObj = null;

                // Case 1: YouTube Channel ID (starts with UC and is 24 chars)
                Matcher ucMatcher = Pattern.compile("(UC[a-zA-Z0-9_-]{22})").matcher(rawQuery);
                if (ucMatcher.find()) {
                    String channelId = ucMatcher.group(1);
                    String url = "https://www.googleapis.com/youtube/v3/channels?part=snippet,statistics&id=" 
                            + channelId + "&key=" + API_KEY;
                    targetChannelObj = getFirstItem(url);
                }

                // Case 2: Handle (@handle) - ensure leading @ is present for API v3
                if (targetChannelObj == null) {
                    String handle = null;
                    if (rawQuery.contains("@")) {
                        Matcher hMatcher = Pattern.compile("@([a-zA-Z0-9._-]+)").matcher(rawQuery);
                        if (hMatcher.find()) {
                            handle = "@" + hMatcher.group(1);
                        }
                    } else if (!rawQuery.contains(" ") && !rawQuery.contains("/")) {
                        handle = "@" + rawQuery;
                    }

                    if (handle != null) {
                        String handleUrl = "https://www.googleapis.com/youtube/v3/channels?part=snippet,statistics&forHandle=" 
                                + URLEncoder.encode(handle, "UTF-8") + "&key=" + API_KEY;
                        targetChannelObj = getFirstItem(handleUrl);
                    }
                }

                // Case 3: Legacy Username search
                if (targetChannelObj == null && !rawQuery.contains(" ") && !rawQuery.contains("/")) {
                    String userUrl = "https://www.googleapis.com/youtube/v3/channels?part=snippet,statistics&forUsername=" 
                            + URLEncoder.encode(rawQuery.replace("@", ""), "UTF-8") + "&key=" + API_KEY;
                    targetChannelObj = getFirstItem(userUrl);
                }

                // Case 4: General Search Fallback
                if (targetChannelObj == null) {
                    String cleanQuery = rawQuery.replace("https://www.youtube.com/", "")
                                                .replace("https://youtube.com/", "")
                                                .replace("@", "");
                    String searchUrl = "https://www.googleapis.com/youtube/v3/search?part=snippet&type=channel&maxResults=1&q=" 
                            + URLEncoder.encode(cleanQuery, "UTF-8") + "&key=" + API_KEY;
                    JSONObject searchJson = getJson(searchUrl);
                    JSONArray items = searchJson.optJSONArray("items");
                    if (items != null && items.length() > 0) {
                        String foundId = items.getJSONObject(0).getJSONObject("snippet").getString("channelId");
                        String channelUrl = "https://www.googleapis.com/youtube/v3/channels?part=snippet,statistics&id=" 
                                + foundId + "&key=" + API_KEY;
                        targetChannelObj = getFirstItem(channelUrl);
                    }
                }

                if (targetChannelObj == null) {
                    mainHandler.post(() -> Toast.makeText(this, "Channel not found. Try pasting the channel ID (UC...) or handle (@name)", Toast.LENGTH_LONG).show());
                    return;
                }

                // Parse Channel Details
                String channelId = targetChannelObj.optString("id", "");
                JSONObject snippet = targetChannelObj.getJSONObject("snippet");
                JSONObject stats = targetChannelObj.getJSONObject("statistics");

                String title = snippet.getString("title");
                String customUrl = snippet.optString("customUrl", "");
                if (customUrl.isEmpty()) {
                    customUrl = rawQuery.startsWith("@") ? rawQuery : "@" + title.replaceAll("\\s+", "").toLowerCase();
                } else if (!customUrl.startsWith("@")) {
                    customUrl = "@" + customUrl;
                }

                String desc = snippet.optString("description", "No description provided.");
                String countryCode = snippet.optString("country", "");
                String publishedAt = snippet.optString("publishedAt", "");

                long subsCount = stats.optLong("subscriberCount", 0);
                long videoCount = stats.optLong("videoCount", 0);
                long viewCount = stats.optLong("viewCount", 0);

                // Format Date
                String formattedDate = "Unknown";
                if (!publishedAt.isEmpty()) {
                    try {
                        SimpleDateFormat parser = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
                        Date d = parser.parse(publishedAt.substring(0, 10));
                        if (d != null) {
                            formattedDate = new SimpleDateFormat("MMM d, yyyy", Locale.US).format(d);
                        }
                    } catch (Exception ignored) {}
                }

                // Format Country
                String countryDisplay = "Not Specified";
                if (!countryCode.isEmpty()) {
                    Locale locale = new Locale("", countryCode);
                    countryDisplay = getCountryFlag(countryCode) + "  " + locale.getDisplayCountry();
                }

                boolean isEligible = subsCount >= 1000 && videoCount >= 3;

                // Download Avatar
                String avatarUrl = "";
                JSONObject thumbs = snippet.optJSONObject("thumbnails");
                if (thumbs != null) {
                    JSONObject high = thumbs.optJSONObject("high");
                    JSONObject def = thumbs.optJSONObject("default");
                    avatarUrl = high != null ? high.optString("url") : (def != null ? def.optString("url") : "");
                }

                Bitmap avatarBmp = null;
                if (!avatarUrl.isEmpty()) {
                    try {
                        InputStream in = new URL(avatarUrl).openStream();
                        avatarBmp = BitmapFactory.decodeStream(in);
                        in.close();
                    } catch (Exception ignored) {}
                }

                final Bitmap finalAvatar = avatarBmp;
                final String finalDate = formattedDate;
                final String finalCountry = countryDisplay;
                final String finalHandle = customUrl;

                mainHandler.post(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        tvTitle.setText(title);
                        tvHandle.setText(finalHandle);
                        tvChannelId.setText(channelId);
                        tvSubscribers.setText(subsCount > 0 ? formatMetric(subsCount) : "Hidden");
                        tvTotalVideos.setText(formatMetric(videoCount));
                        tvTotalViews.setText(formatMetric(viewCount));
                        tvCountry.setText(finalCountry);
                        tvJoinedDate.setText(finalDate);
                        tvDesc.setText(desc);

                        if (isEligible) {
                            tvMonetizationBadge.setText("💰 Partner Eligible (Likely Monetized)");
                            tvMonetizationBadge.setTextColor(Color.parseColor("#16A34A"));
                        } else {
                            tvMonetizationBadge.setText("⚠ Below Partner Threshold (<1K Subs)");
                            tvMonetizationBadge.setTextColor(Color.parseColor("#E11D48"));
                        }

                        if (finalAvatar != null && ivAvatar != null) {
                            ivAvatar.setImageBitmap(finalAvatar);
                        }
                        cardInfo.setVisibility(View.VISIBLE);
                    }
                });

            } catch (Exception e) {
                mainHandler.post(() -> Toast.makeText(this, "Error finding channel: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        });
    }

    private JSONObject getFirstItem(String urlStr) {
        try {
            JSONObject root = getJson(urlStr);
            JSONArray items = root.optJSONArray("items");
            if (items != null && items.length() > 0) {
                return items.getJSONObject(0);
            }
        } catch (Exception ignored) {}
        return null;
    }

    private JSONObject getJson(String urlStr) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(8000);
        conn.setReadTimeout(8000);
        BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) sb.append(line);
        reader.close();
        conn.disconnect();
        return new JSONObject(sb.toString());
    }

    private String getCountryFlag(String countryCode) {
        if (countryCode == null || countryCode.length() != 2) return "🌐";
        int firstChar = Character.codePointAt(countryCode.toUpperCase(Locale.US), 0) - 0x41 + 0x1F1E6;
        int secondChar = Character.codePointAt(countryCode.toUpperCase(Locale.US), 1) - 0x41 + 0x1F1E6;
        return new String(Character.toChars(firstChar)) + new String(Character.toChars(secondChar));
    }

    private String formatMetric(long count) {
        if (count >= 1_000_000_000) return String.format(Locale.US, "%.1fB", count / 1_000_000_000.0);
        if (count >= 1_000_000) return String.format(Locale.US, "%.1fM", count / 1_000_000.0);
        if (count >= 1_000) return String.format(Locale.US, "%.1fK", count / 1_000.0);
        return String.valueOf(count);
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
