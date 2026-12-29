package com.youseo.pro2;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import org.json.JSONArray;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class KeywordResearchActivity extends AppCompatActivity {

    private TextInputEditText etKeyword;
    private TextView tvVolume, tvCompetition;
    private RecyclerView rvRelated;

    private final List<String> relatedKeywords = new ArrayList<>();
    private KeywordAdapter adapter;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            // 1. Edge-to-Edge Setup
            WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
            setContentView(R.layout.activity_keyword_research);

            // 2. Status Bar Styling
            int statusBarColor = ContextCompat.getColor(this, android.R.color.transparent);
            getWindow().setStatusBarColor(statusBarColor);

            WindowInsetsControllerCompat insetsController =
                    new WindowInsetsControllerCompat(getWindow(), getWindow().getDecorView());
            insetsController.setAppearanceLightStatusBars(true);

            // 3. Initialize Views
            AppBarLayout appBarLayout = findViewById(R.id.appBarLayout);
            MaterialToolbar toolbar = findViewById(R.id.toolbar);
            etKeyword = findViewById(R.id.etKeywordSearch);
            tvVolume = findViewById(R.id.tvVolumeScore);
            tvCompetition = findViewById(R.id.tvCompetitionScore);
            rvRelated = findViewById(R.id.rvRelatedKeywords);
            MaterialButton btnAnalyze = findViewById(R.id.btnAnalyzeKeyword);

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

            // 6. Recycler Adapter Setup
            if (rvRelated != null) {
                rvRelated.setLayoutManager(new LinearLayoutManager(this));
                adapter = new KeywordAdapter(relatedKeywords);
                rvRelated.setAdapter(adapter);
            }

            // 7. Analyze Action with Unity Ads Interstitial (Show ONLY, No Preload)
            if (btnAnalyze != null) {
                btnAnalyze.setOnClickListener(v -> {
                    String q = etKeyword != null && etKeyword.getText() != null 
                            ? etKeyword.getText().toString().trim() : "";
                    if (q.isEmpty()) {
                        Toast.makeText(this, "Enter keyword to analyze", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    UnityAdsManager.getInstance(this).showInterstitial(this, () -> analyzeKeyword(q));
                });
            }

        } catch (Exception e) {
            Toast.makeText(this, "Initialization error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void analyzeKeyword(String query) {
        executor.execute(() -> {
            List<String> related = new ArrayList<>();
            try {
                String urlStr = "https://suggestqueries.google.com/complete/search?client=firefox&ds=yt&q=" 
                        + URLEncoder.encode(query, "UTF-8");
                HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                conn.setRequestProperty("User-Agent", "Mozilla/5.0");

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                reader.close();
                conn.disconnect();

                JSONArray json = new JSONArray(sb.toString());
                JSONArray arr = json.getJSONArray(1);
                for (int i = 0; i < arr.length(); i++) {
                    related.add(arr.getString(i));
                }
            } catch (Exception ignored) {}

            int lengthScore = Math.min(100, Math.max(20, 100 - (query.length() * 4)));
            int volumeScore = Math.min(95, 40 + (related.size() * 5));

            mainHandler.post(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    if (tvVolume != null) tvVolume.setText(volumeScore + "/100 (High)");
                    if (tvCompetition != null) tvCompetition.setText(lengthScore + "/100 (Medium)");
                    relatedKeywords.clear();
                    relatedKeywords.addAll(related);
                    if (adapter != null) {
                        adapter.notifyDataSetChanged();
                    }
                }
            });
        });
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }

    private static class KeywordAdapter extends RecyclerView.Adapter<KeywordAdapter.VH> {
        private final List<String> list;

        KeywordAdapter(List<String> list) {
            this.list = list;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(android.R.layout.simple_list_item_1, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            holder.text.setText("• " + list.get(position));
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        static class VH extends RecyclerView.ViewHolder {
            final TextView text;

            VH(View v) {
                super(v);
                text = v.findViewById(android.R.id.text1);
            }
        }
    }
}
