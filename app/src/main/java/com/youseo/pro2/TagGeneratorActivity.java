package com.youseo.pro2;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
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
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import org.json.JSONArray;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TagGeneratorActivity extends AppCompatActivity {

    private TextInputEditText etKeyword;
    private ChipGroup chipGroupTags;
    private MaterialCardView cardResults;
    private MaterialButton btnGenerate;

    private final List<String> currentTags = new ArrayList<>();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 1. Enable Edge-to-Edge
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_tag_generator);

        // 2. Set Status Bar Appearance
        int statusBarColor = ContextCompat.getColor(this, android.R.color.transparent);
        getWindow().setStatusBarColor(statusBarColor);

        WindowInsetsControllerCompat insetsController =
                new WindowInsetsControllerCompat(getWindow(), getWindow().getDecorView());
        insetsController.setAppearanceLightStatusBars(true);

        // 3. Initialize Views
        AppBarLayout appBarLayout = findViewById(R.id.appBarLayout);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        etKeyword = findViewById(R.id.etKeyword);
        chipGroupTags = findViewById(R.id.chipGroupTags);
        cardResults = findViewById(R.id.cardResults);
        btnGenerate = findViewById(R.id.btnGenerateTags);
        MaterialButton btnCopyAll = findViewById(R.id.btnCopyAllTags);

        // 4. Handle System Insets (Top Status Bar)
        if (appBarLayout != null) {
            ViewCompat.setOnApplyWindowInsetsListener(appBarLayout, (view, windowInsets) -> {
                int statusBarInset = windowInsets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
                view.setPadding(0, statusBarInset, 0, 0);
                return windowInsets;
            });
        }

        // 5. Toolbar Back Navigation
        if (toolbar != null) {
            toolbar.setNavigationOnClickListener(v -> finish());
        }

        // 6. Generate Action with Unity Ads Interstitial (Show ONLY, No Preload)
        if (btnGenerate != null) {
            btnGenerate.setOnClickListener(v -> {
                String query = etKeyword.getText() != null ? etKeyword.getText().toString().trim() : "";
                if (query.isEmpty()) {
                    Toast.makeText(this, "Please enter a keyword or topic", Toast.LENGTH_SHORT).show();
                    return;
                }

                UnityAdsManager.getInstance(this).showInterstitial(this, () -> {
                    btnGenerate.setEnabled(false);
                    btnGenerate.setText("Generating Tags...");
                    fetchTags(query);
                });
            });
        }

        // 7. Copy All Tags to Clipboard
        if (btnCopyAll != null) {
            btnCopyAll.setOnClickListener(v -> {
                if (currentTags.isEmpty()) {
                    Toast.makeText(this, "No tags available to copy", Toast.LENGTH_SHORT).show();
                    return;
                }
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < currentTags.size(); i++) {
                    sb.append(currentTags.get(i));
                    if (i < currentTags.size() - 1) sb.append(", ");
                }
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(ClipData.newPlainText("Tags", sb.toString()));
                    Toast.makeText(this, "Copied tags to clipboard!", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    private void fetchTags(String query) {
        executor.execute(() -> {
            List<String> results = new ArrayList<>();
            String errorMessage = null;

            try {
                String encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name());
                String urlStr = "https://suggestqueries.google.com/complete/search?client=firefox&ds=yt&q=" + encoded;

                URL url = new URL(urlStr);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)");

                int responseCode = conn.getResponseCode();
                if (responseCode == 200) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                    StringBuilder response = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                    reader.close();

                    JSONArray json = new JSONArray(response.toString());
                    if (json.length() > 1) {
                        JSONArray suggestions = json.getJSONArray(1);
                        for (int i = 0; i < suggestions.length(); i++) {
                            results.add(suggestions.getString(i));
                        }
                    }
                } else {
                    errorMessage = "Server returned code: " + responseCode;
                }
                conn.disconnect();

            } catch (Exception e) {
                errorMessage = e.getMessage();
            }

            final List<String> finalResults = results;
            final String finalError = errorMessage;

            mainHandler.post(() -> {
                if (isFinishing() || isDestroyed()) return;

                if (btnGenerate != null) {
                    btnGenerate.setEnabled(true);
                    btnGenerate.setText("Generate High-Ranking Tags");
                }

                if (finalError != null) {
                    Toast.makeText(TagGeneratorActivity.this, "Error: " + finalError, Toast.LENGTH_SHORT).show();
                    return;
                }

                if (finalResults.isEmpty()) {
                    Toast.makeText(TagGeneratorActivity.this, "No tags found for this query. Try broader keywords.", Toast.LENGTH_SHORT).show();
                    return;
                }

                currentTags.clear();
                currentTags.addAll(finalResults);

                chipGroupTags.removeAllViews();
                for (String tag : finalResults) {
                    Chip chip = new Chip(TagGeneratorActivity.this);
                    chip.setText(tag);
                    chip.setCheckable(false);
                    chip.setOnClickListener(c -> {
                        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                        if (cm != null) {
                            cm.setPrimaryClip(ClipData.newPlainText("Tag", tag));
                            Toast.makeText(TagGeneratorActivity.this, "Copied: " + tag, Toast.LENGTH_SHORT).show();
                        }
                    });
                    chipGroupTags.addView(chip);
                }

                if (cardResults != null) {
                    cardResults.setVisibility(View.VISIBLE);
                }
            });
        });
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
