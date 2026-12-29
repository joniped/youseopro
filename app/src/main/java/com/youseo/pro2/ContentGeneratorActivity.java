package com.youseo.pro2;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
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
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ContentGeneratorActivity extends AppCompatActivity {

    private static final String PROXY_ENDPOINT = "https://rankmytube.vercel.app/api/protectofkey";
    private static final String MODEL_NAME = "gemini-3.5-flash-lite";
    private static final int MAX_DAILY_LIMIT = 5;
    private static final String PREFS_NAME = "YouSeoAiLimits";
    private static final String KEY_DATE = "last_generation_date";
    private static final String KEY_COUNT = "daily_generation_count";

    private TextInputEditText etPrompt;
    private ChipGroup chipGroupType;
    private MaterialCardView cardResult;
    private TextView tvOutput;
    private LinearProgressIndicator progressAi;
    private MaterialButton btnGenerate;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            // 1. Edge-to-Edge Setup
            WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
            setContentView(R.layout.activity_content_generator);

            // 2. Status Bar Appearance
            int statusBarColor = ContextCompat.getColor(this, android.R.color.transparent);
            getWindow().setStatusBarColor(statusBarColor);

            WindowInsetsControllerCompat insetsController =
                    new WindowInsetsControllerCompat(getWindow(), getWindow().getDecorView());
            insetsController.setAppearanceLightStatusBars(true);

            // 3. Initialize Views
            AppBarLayout appBarLayout = findViewById(R.id.appBarLayout);
            MaterialToolbar toolbar = findViewById(R.id.toolbar);
            etPrompt = findViewById(R.id.etContentPrompt);
            chipGroupType = findViewById(R.id.chipGroupContentType);
            cardResult = findViewById(R.id.cardAiResult);
            tvOutput = findViewById(R.id.tvAiOutputText);
            progressAi = findViewById(R.id.progressAi);

            btnGenerate = findViewById(R.id.btnGenerateAiContent);
            MaterialButton btnCopy = findViewById(R.id.btnCopyResult);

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

            // 6. Refresh 5 Daily Quota State
            refreshQuotaState();

            // 7. Generate Button Action with Unity Ads Interstitial (Show ONLY, No Preload)
            if (btnGenerate != null) {
                btnGenerate.setOnClickListener(v -> {
                    if (!isNetworkConnected()) {
                        Toast.makeText(this, "No internet connection. Please check your data or Wi-Fi.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (!canGenerateToday()) {
                        Toast.makeText(this, "Daily limit reached (5/5 used). Unlocks tomorrow!", Toast.LENGTH_LONG).show();
                        return;
                    }

                    String topic = etPrompt != null && etPrompt.getText() != null
                            ? etPrompt.getText().toString().trim() : "";
                    if (topic.isEmpty()) {
                        Toast.makeText(this, "Please enter your video topic", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    UnityAdsManager.getInstance(this).showInterstitial(this, () -> callBackendProxy(topic));
                });
            }

            // 8. Copy Result
            if (btnCopy != null) {
                btnCopy.setOnClickListener(v -> {
                    String content = tvOutput.getText().toString();
                    if (!content.isEmpty()) {
                        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                        cm.setPrimaryClip(ClipData.newPlainText("AI Content", content));
                        Toast.makeText(this, "Copied to clipboard!", Toast.LENGTH_SHORT).show();
                    }
                });
            }

        } catch (Exception e) {
            Toast.makeText(this, "Initialization error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private boolean isNetworkConnected() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm != null) {
            NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
            return activeNetwork != null && activeNetwork.isConnected();
        }
        return false;
    }

    private boolean canGenerateToday() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        String lastDate = prefs.getString(KEY_DATE, "");

        if (!today.equals(lastDate)) {
            prefs.edit().putString(KEY_DATE, today).putInt(KEY_COUNT, 0).apply();
            return true;
        }

        int count = prefs.getInt(KEY_COUNT, 0);
        return count < MAX_DAILY_LIMIT;
    }

    private void incrementDailyUsage() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        int count = prefs.getInt(KEY_COUNT, 0);
        prefs.edit().putString(KEY_DATE, today).putInt(KEY_COUNT, count + 1).apply();
    }

    private void refreshQuotaState() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        String lastDate = prefs.getString(KEY_DATE, "");

        int count = today.equals(lastDate) ? prefs.getInt(KEY_COUNT, 0) : 0;
        int remaining = Math.max(0, MAX_DAILY_LIMIT - count);

        if (btnGenerate != null) {
            if (remaining <= 0) {
                btnGenerate.setEnabled(false);
                btnGenerate.setText("Locked (0/5 Left Today)");
            } else {
                btnGenerate.setEnabled(true);
                btnGenerate.setText("Generate Content (" + remaining + "/5 Left Today)");
            }
        }
    }

    private void callBackendProxy(String topic) {
        if (progressAi != null) progressAi.setVisibility(View.VISIBLE);
        if (btnGenerate != null) {
            btnGenerate.setEnabled(false);
            btnGenerate.setText("Engineering Viral SEO Content...");
        }

        int checkedId = chipGroupType.getCheckedChipId();
        String promptInstruction;
        String styleType;

        if (checkedId == R.id.chipTitle) {
            styleType = "Viral 1M+ View Titles";
            promptInstruction = "You are an elite YouTube growth engineer helping creators gain over 1,000,000 views. "
                    + "Generate exactly 3 viral, high-CTR, algorithmically optimized titles for a video about: '" + topic + "'. "
                    + "Rules: "
                    + "1. Each title MUST be under 60 characters for mobile display. "
                    + "2. Use intense curiosity gaps, high stakes, or counter-intuitive psychology. "
                    + "3. DO NOT use any asterisks (*) anywhere in the response. "
                    + "4. Return only the 3 numbered titles, each on a fresh line.";
        } else if (checkedId == R.id.chipDescription) {
            styleType = "1M+ View SEO Description";
            promptInstruction = "You are a top YouTube SEO specialist. Write an algorithm-dominating description designed to rank for search and suggested videos about: '" + topic + "'. "
                    + "Include: "
                    + "1. A search-optimized first 2 sentences packed with high-intent keywords. "
                    + "2. Clear timestamp placeholders (e.g. 0:00 Intro, 01:45 The Secret Method). "
                    + "3. High-converting subscriber CTA. "
                    + "4. Exactly 8 hyper-targeted searchable hashtags. "
                    + "5. CRITICAL: DO NOT include any asterisks (*) anywhere in the text.";
        } else {
            styleType = "Viral Retention Script";
            promptInstruction = "You are a YouTube scriptwriter for channels with millions of subscribers. "
                    + "Write a retention-optimized script framework designed to maximize Average View Duration (AVD) for: '" + topic + "'. "
                    + "Structure: "
                    + "[THE 3-SECOND HOOK]: Gripping visual and verbal hook to prevent swipe-away. "
                    + "[THE RETENTION BRIDGE]: Teasing the ultimate takeaway to guarantee watch time. "
                    + "[CORE VALUE & DEMONSTRATION]: 3 rapid-fire actionable steps with pattern interrupts. "
                    + "[END-SCREEN VIEWER LOOP]: A seamless transition to keep viewers watching another video. "
                    + "CRITICAL: Absolutely DO NOT use any asterisks (*) or markdown symbols anywhere in your output.";
        }

        executor.execute(() -> {
            String resultText;
            boolean isSuccess = false;

            try {
                JSONObject dataObj = new JSONObject();
                dataObj.put("topic", topic);
                dataObj.put("style", styleType);
                dataObj.put("language", "English");

                JSONObject rootBody = new JSONObject();
                rootBody.put("model", MODEL_NAME);
                rootBody.put("prompt", promptInstruction);
                rootBody.put("data", dataObj);

                URL url = new URL(PROXY_ENDPOINT);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                conn.setRequestProperty("Accept", "application/json");
                conn.setDoOutput(true);
                conn.setDoInput(true);
                conn.setConnectTimeout(25000);
                conn.setReadTimeout(25000);

                byte[] postBytes = rootBody.toString().getBytes(StandardCharsets.UTF_8);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(postBytes);
                    os.flush();
                }

                int responseCode = conn.getResponseCode();
                InputStream is = (responseCode >= 200 && responseCode < 400) 
                        ? conn.getInputStream() 
                        : conn.getErrorStream();

                BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append("\n");
                }
                reader.close();
                conn.disconnect();

                String raw = sb.toString().trim();
                JSONObject responseObj = new JSONObject(raw);

                if (responseObj.optBoolean("success", false)) {
                    isSuccess = true;
                    Object resultObj = responseObj.get("result");

                    if (resultObj instanceof JSONObject) {
                        JSONObject resJson = (JSONObject) resultObj;
                        JSONArray titles = resJson.optJSONArray("titles");
                        if (titles != null) {
                            StringBuilder list = new StringBuilder("🔥 HIGH CTR TITLES (1M+ POTENTIAL):\n\n");
                            int limit = Math.min(3, titles.length());
                            for (int i = 0; i < limit; i++) {
                                list.append(i + 1).append(". ").append(sanitizeOutput(titles.getString(i))).append("\n\n");
                            }
                            resultText = list.toString().trim();
                        } else {
                            resultText = sanitizeOutput(resJson.toString(2));
                        }
                    } else {
                        String clean = resultObj.toString()
                                .replace("```json", "")
                                .replace("```", "")
                                .trim();

                        if (clean.startsWith("{") && clean.endsWith("}")) {
                            JSONObject parsed = new JSONObject(clean);
                            JSONArray titles = parsed.optJSONArray("titles");
                            if (titles != null) {
                                StringBuilder list = new StringBuilder("🔥 HIGH CTR TITLES (1M+ POTENTIAL):\n\n");
                                int limit = Math.min(3, titles.length());
                                for (int i = 0; i < limit; i++) {
                                    list.append(i + 1).append(". ").append(sanitizeOutput(titles.getString(i))).append("\n\n");
                                }
                                resultText = list.toString().trim();
                            } else {
                                resultText = sanitizeOutput(clean);
                            }
                        } else {
                            resultText = sanitizeOutput(clean);
                        }
                    }
                } else {
                    resultText = responseObj.optString("error", "Generation failed. Please try again.");
                }

            } catch (Exception e) {
                resultText = "Connection error: " + e.getMessage() + "\nPlease verify your internet connection.";
            }

            if (isSuccess) {
                incrementDailyUsage();
            }

            final String output = resultText;
            mainHandler.post(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    if (progressAi != null) progressAi.setVisibility(View.GONE);
                    refreshQuotaState();
                    tvOutput.setText(output);
                    cardResult.setVisibility(View.VISIBLE);
                }
            });
        });
    }

    private String sanitizeOutput(String input) {
        if (input == null) return "";
        return input.replace("*", "")
                    .replace("`", "")
                    .replaceAll("(?m)^[ \\t]*[#_]+[ \\t]*", "")
                    .replaceAll("(?m)[ \\t]*[#_]+[ \\t]*$", "")
                    .replaceAll("(?m)^\"|\"$", "")
                    .trim();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshQuotaState();
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
