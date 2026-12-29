package com.youseo.pro2;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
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
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class RankCheckerActivity extends AppCompatActivity {

    private static final String API_KEY = "AIzaSyBQMYbvAbmY7mDTsJtU-oDiSnetDDYVdmw";

    private TextInputEditText etUrl, etKeyword;
    private MaterialCardView cardRank;
    private TextView tvRankPosition, tvRankDetails;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private static final Map<String, String> CATEGORY_MAP = new HashMap<>();
    static {
        CATEGORY_MAP.put("1", "Film & Animation");
        CATEGORY_MAP.put("2", "Autos & Vehicles");
        CATEGORY_MAP.put("10", "Music");
        CATEGORY_MAP.put("15", "Pets & Animals");
        CATEGORY_MAP.put("17", "Sports");
        CATEGORY_MAP.put("19", "Travel & Events");
        CATEGORY_MAP.put("20", "Gaming");
        CATEGORY_MAP.put("22", "People & Blogs");
        CATEGORY_MAP.put("23", "Comedy");
        CATEGORY_MAP.put("24", "Entertainment");
        CATEGORY_MAP.put("25", "News & Politics");
        CATEGORY_MAP.put("26", "Howto & Style");
        CATEGORY_MAP.put("27", "Education");
        CATEGORY_MAP.put("28", "Science & Technology");
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            // 1. Edge-to-Edge Setup
            WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
            setContentView(R.layout.activity_rank_checker);

            // 2. Status Bar Appearance
            int statusBarColor = ContextCompat.getColor(this, android.R.color.transparent);
            getWindow().setStatusBarColor(statusBarColor);

            WindowInsetsControllerCompat insetsController =
                    new WindowInsetsControllerCompat(getWindow(), getWindow().getDecorView());
            insetsController.setAppearanceLightStatusBars(true);

            // 3. Initialize Views
            AppBarLayout appBarLayout = findViewById(R.id.appBarLayout);
            MaterialToolbar toolbar = findViewById(R.id.toolbar);
            etUrl = findViewById(R.id.etRankUrl);
            etKeyword = findViewById(R.id.etRankKeyword);
            cardRank = findViewById(R.id.cardRankDisplay);
            tvRankPosition = findViewById(R.id.tvRankPosition);
            tvRankDetails = findViewById(R.id.tvRankDetails);
            MaterialButton btnCheck = findViewById(R.id.btnCheckRank);

            // 4. Handle System Insets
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

            // 6. Check Rank Action with Unity Ads Interstitial (Show ONLY, No Preload)
            if (btnCheck != null) {
                btnCheck.setOnClickListener(v -> {
                    String url = etUrl != null && etUrl.getText() != null 
                            ? etUrl.getText().toString().trim() : "";
                    String keyword = etKeyword != null && etKeyword.getText() != null 
                            ? etKeyword.getText().toString().trim() : "";

                    String targetVideoId = extractVideoId(url);
                    if (targetVideoId == null) {
                        Toast.makeText(this, "Please enter a valid YouTube video link or ID", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (keyword.isEmpty()) {
                        Toast.makeText(this, "Please enter a target search keyword", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    UnityAdsManager.getInstance(this).showInterstitial(this, () -> {
                        btnCheck.setEnabled(false);
                        btnCheck.setText("Checking Rank...");
                        checkVideoRanking(targetVideoId, keyword, btnCheck);
                    });
                });
            }

        } catch (Exception e) {
            Toast.makeText(this, "Initialization error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void checkVideoRanking(String targetVideoId, String keyword, MaterialButton btnCheck) {
        executor.execute(() -> {
            int rank = -1;
            String categoryName = "General";

            try {
                // Step 1: Fetch Video Metadata to detect Category
                String videoApiUrl = "https://www.googleapis.com/youtube/v3/videos?part=snippet&id=" 
                        + targetVideoId + "&key=" + API_KEY;
                JSONObject videoJson = getJson(videoApiUrl);
                JSONArray videoItems = videoJson.optJSONArray("items");

                if (videoItems != null && videoItems.length() > 0) {
                    String categoryId = videoItems.getJSONObject(0).getJSONObject("snippet").optString("categoryId", "");
                    if (CATEGORY_MAP.containsKey(categoryId)) {
                        categoryName = CATEGORY_MAP.get(categoryId);
                    }
                }

                // Step 2: Query Search Endpoint up to 50 results
                String searchUrl = "https://www.googleapis.com/youtube/v3/search?part=id&maxResults=50&type=video&q=" 
                        + URLEncoder.encode(keyword, "UTF-8") + "&key=" + API_KEY;
                JSONObject searchJson = getJson(searchUrl);
                JSONArray searchItems = searchJson.optJSONArray("items");

                if (searchItems != null) {
                    for (int i = 0; i < searchItems.length(); i++) {
                        JSONObject item = searchItems.getJSONObject(i);
                        JSONObject idObj = item.optJSONObject("id");
                        if (idObj != null) {
                            String vid = idObj.optString("videoId", "");
                            if (targetVideoId.equals(vid)) {
                                rank = i + 1;
                                break;
                            }
                        }
                    }
                }

            } catch (Exception ignored) {}

            final int finalRank = rank;
            final String finalCategory = categoryName;

            mainHandler.post(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    btnCheck.setEnabled(true);
                    btnCheck.setText("Check Search Rank");

                    cardRank.setVisibility(View.VISIBLE);
                    if (finalRank != -1) {
                        tvRankPosition.setText("#" + finalRank);
                        tvRankDetails.setText("Ranks #" + finalRank + " for \"" + keyword + "\" in " + finalCategory);
                    } else {
                        tvRankPosition.setText(">50");
                        tvRankDetails.setText("Not found in top 50 search results for \"" + keyword + "\" (" + finalCategory + ")");
                    }
                }
            });
        });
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
