package com.youseo.pro2;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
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
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TrendingVideoActivity extends AppCompatActivity {

    private static final String API_KEY = "AIzaSyBQMYbvAbmY7mDTsJtU-oDiSnetDDYVdmw";

    private RecyclerView rvTrending;
    private TrendingAdapter adapter;
    private final List<VideoItem> videoList = new ArrayList<>();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newFixedThreadPool(4);

    private String selectedCountryCode = "DZ";
    private String selectedCountryName = "Algeria";
    private String selectedCountryFlag = "🇩🇿";

    // Fast image cache for smooth 50-item scrolling
    private static final LruCache<String, Bitmap> imageCache =
            new LruCache<>((int) (Runtime.getRuntime().maxMemory() / 1024 / 8));

    // Full YouTube Region Dataset
    private final String[][] COUNTRIES = {
            {"Algeria", "DZ", "🇩🇿"}, {"Argentina", "AR", "🇦🇷"}, {"Australia", "AU", "🇦🇺"},
            {"Austria", "AT", "🇦🇹"}, {"Azerbaijan", "AZ", "🇦🇿"}, {"Bahrain", "BH", "🇧🇭"},
            {"Bangladesh", "BD", "🇧🇩"}, {"Belarus", "BY", "🇧🇾"}, {"Belgium", "BE", "🇧🇪"},
            {"Bolivia", "BO", "🇧🇴"}, {"Bosnia & Herzegovina", "BA", "🇧🇦"}, {"Brazil", "BR", "🇧🇷"},
            {"Bulgaria", "BG", "🇧🇬"}, {"Canada", "CA", "🇨🇦"}, {"Chile", "CL", "🇨🇱"},
            {"Colombia", "CO", "🇨🇴"}, {"Costa Rica", "CR", "🇨🇷"}, {"Croatia", "HR", "🇭🇷"},
            {"Cyprus", "CY", "🇨🇾"}, {"Czech Republic", "CZ", "🇨🇿"}, {"Denmark", "DK", "🇩🇰"},
            {"Dominican Republic", "DO", "🇩🇴"}, {"Ecuador", "EC", "🇪🇨"}, {"Egypt", "EG", "🇪🇬"},
            {"El Salvador", "SV", "🇸🇻"}, {"Estonia", "EE", "🇪🇪"}, {"Finland", "FI", "🇫🇮"},
            {"France", "FR", "🇫🇷"}, {"Georgia", "GE", "🇬🇪"}, {"Germany", "DE", "🇩🇪"},
            {"Ghana", "GH", "🇬🇭"}, {"Greece", "GR", "🇬🇷"}, {"Guatemala", "GT", "🇬🇹"},
            {"Honduras", "HN", "🇭🇳"}, {"Hong Kong", "HK", "🇭🇰"}, {"Hungary", "HU", "🇭🇺"},
            {"Iceland", "IS", "🇮🇸"}, {"India", "IN", "🇮🇳"}, {"Indonesia", "ID", "🇮🇩"},
            {"Iraq", "IQ", "🇮🇶"}, {"Ireland", "IE", "🇮🇪"}, {"Israel", "IL", "🇮🇱"},
            {"Italy", "IT", "🇮🇹"}, {"Jamaica", "JM", "🇯🇲"}, {"Japan", "JP", "🇯🇵"},
            {"Jordan", "JO", "🇯🇴"}, {"Kazakhstan", "KZ", "🇰🇿"}, {"Kenya", "KE", "🇰🇪"},
            {"Kuwait", "KW", "🇰🇼"}, {"Latvia", "LV", "🇱🇻"}, {"Lebanon", "LB", "🇱🇧"},
            {"Libya", "LY", "🇱🇾"}, {"Lithuania", "LT", "🇱🇹"}, {"Luxembourg", "LU", "🇱🇺"},
            {"Malaysia", "MY", "🇲🇾"}, {"Mexico", "MX", "🇲🇽"}, {"Morocco", "MA", "🇲🇦"},
            {"Nepal", "NP", "🇳🇵"}, {"Netherlands", "NL", "🇳🇱"}, {"New Zealand", "NZ", "🇳🇿"},
            {"Nigeria", "NG", "🇳🇬"}, {"Norway", "NO", "🇳🇴"}, {"Oman", "OM", "🇴🇲"},
            {"Pakistan", "PK", "🇵🇰"}, {"Panama", "PA", "🇵🇦"}, {"Peru", "PE", "🇵🇪"},
            {"Philippines", "PH", "🇵🇭"}, {"Poland", "PL", "🇵🇱"}, {"Portugal", "PT", "🇵🇹"},
            {"Qatar", "QA", "🇶🇦"}, {"Romania", "RO", "🇷🇴"}, {"Saudi Arabia", "SA", "🇸🇦"},
            {"Senegal", "SN", "🇸🇳"}, {"Serbia", "RS", "🇷🇸"}, {"Singapore", "SG", "🇸🇬"},
            {"Slovakia", "SK", "🇸🇰"}, {"South Africa", "ZA", "🇿🇦"}, {"South Korea", "KR", "🇰🇷"},
            {"Spain", "ES", "🇪🇸"}, {"Sri Lanka", "LK", "🇱🇰"}, {"Sweden", "SE", "🇸🇪"},
            {"Switzerland", "CH", "🇨🇭"}, {"Taiwan", "TW", "🇹🇼"}, {"Tanzania", "TZ", "🇹🇿"},
            {"Thailand", "TH", "🇹🇭"}, {"Tunisia", "TN", "🇹🇳"}, {"Turkey", "TR", "🇹🇷"},
            {"Uganda", "UG", "🇺🇬"}, {"Ukraine", "UA", "🇺🇦"}, {"United Arab Emirates", "AE", "🇦🇪"},
            {"United Kingdom", "GB", "🇬🇧"}, {"United States", "US", "🇺🇸"}, {"Vietnam", "VN", "🇻🇳"},
            {"Yemen", "YE", "🇾🇪"}, {"Zimbabwe", "ZW", "🇿🇼"}
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 1. Edge-to-Edge and Clean Status Bar
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_trending_video);

        int statusBarColor = ContextCompat.getColor(this, android.R.color.transparent);
        getWindow().setStatusBarColor(statusBarColor);

        WindowInsetsControllerCompat insetsController =
                new WindowInsetsControllerCompat(getWindow(), getWindow().getDecorView());
        insetsController.setAppearanceLightStatusBars(true);

        // 2. Padding System Insets
        AppBarLayout appBarLayout = findViewById(R.id.appBarLayout);
        ViewCompat.setOnApplyWindowInsetsListener(appBarLayout, (view, windowInsets) -> {
            int statusBarInset = windowInsets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
            view.setPadding(0, statusBarInset, 0, 0);
            return windowInsets;
        });

        // 3. Toolbar Navigation
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        // 4. Recycler & Adapter
        rvTrending = findViewById(R.id.rvTrendingVideos);
        rvTrending.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TrendingAdapter();
        rvTrending.setAdapter(adapter);

        // 5. Initial Load
        fetchTrending(selectedCountryCode);
    }

    private void showCountryPickerDialog() {
        String[] countryNames = new String[COUNTRIES.length];
        for (int i = 0; i < COUNTRIES.length; i++) {
            countryNames[i] = COUNTRIES[i][2] + "  " + COUNTRIES[i][0];
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Select Trending Country");
        builder.setItems(countryNames, (dialog, which) -> {
            selectedCountryName = COUNTRIES[which][0];
            selectedCountryCode = COUNTRIES[which][1];
            selectedCountryFlag = COUNTRIES[which][2];
            adapter.notifyItemChanged(0); // Refresh Header View
            fetchTrending(selectedCountryCode);
        });
        builder.show();
    }

    private void fetchTrending(String regionCode) {
        executor.execute(() -> {
            List<VideoItem> fetched = new ArrayList<>();
            try {
                String endpoint = "https://www.googleapis.com/youtube/v3/videos?part=snippet,statistics&chart=mostPopular&maxResults=50&regionCode="
                        + regionCode + "&key=" + API_KEY;

                HttpURLConnection conn = (HttpURLConnection) new URL(endpoint).openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                reader.close();

                JSONObject root = new JSONObject(sb.toString());
                JSONArray items = root.getJSONArray("items");
                for (int i = 0; i < items.length(); i++) {
                    JSONObject item = items.getJSONObject(i);
                    String videoId = item.getString("id");
                    JSONObject snippet = item.getJSONObject("snippet");
                    JSONObject stats = item.optJSONObject("statistics");

                    String title = snippet.getString("title");
                    String channel = snippet.getString("channelTitle");
                    String thumbUrl = "https://img.youtube.com/vi/" + videoId + "/hqdefault.jpg";

                    long views = stats != null ? stats.optLong("viewCount", 0) : 0;
                    long likes = stats != null ? stats.optLong("likeCount", 0) : 0;
                    long comments = stats != null ? stats.optLong("commentCount", 0) : 0;

                    fetched.add(new VideoItem(
                            videoId,
                            title,
                            channel,
                            thumbUrl,
                            formatMetric(views),
                            formatMetric(likes),
                            formatMetric(comments),
                            "Trending"
                    ));
                }
            } catch (Exception e) {
                mainHandler.post(() -> Toast.makeText(this, "Could not load trending list", Toast.LENGTH_SHORT).show());
            }

            mainHandler.post(() -> {
                videoList.clear();
                videoList.addAll(fetched);
                adapter.notifyDataSetChanged();
            });
        });
    }

    private String formatMetric(long count) {
        if (count >= 1_000_000) return String.format(Locale.US, "%.1fM", count / 1_000_000.0);
        if (count >= 1_000) return String.format(Locale.US, "%.1fK", count / 1_000.0);
        return String.valueOf(count);
    }

    @Override
    protected void onDestroy() {
        executor.shutdown();
        super.onDestroy();
    }

    // --- Data Class ---
    private static class VideoItem {
        final String id, title, channel, thumbUrl, views, likes, comments, category;
        VideoItem(String id, String t, String c, String th, String v, String l, String com, String cat) {
            this.id = id; this.title = t; this.channel = c; this.thumbUrl = th;
            this.views = v; this.likes = l; this.comments = com; this.category = cat;
        }
    }

    // --- Adapter with Header Support ---
    private class TrendingAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private static final int TYPE_HEADER = 0;
        private static final int TYPE_ITEM = 1;

        @Override
        public int getItemViewType(int position) {
            return (position == 0) ? TYPE_HEADER : TYPE_ITEM;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            if (viewType == TYPE_HEADER) {
                View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_trending_header, parent, false);
                return new HeaderViewHolder(v);
            } else {
                View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_trending_video_card, parent, false);
                return new VideoViewHolder(v);
            }
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            if (holder instanceof HeaderViewHolder) {
                HeaderViewHolder h = (HeaderViewHolder) holder;
                h.tvFlag.setText("🔥  " + selectedCountryFlag);
                h.tvCountry.setText(selectedCountryName);
                h.btnSelectCountry.setOnClickListener(v -> showCountryPickerDialog());
            } else if (holder instanceof VideoViewHolder) {
                int videoIndex = position - 1;
                VideoItem item = videoList.get(videoIndex);
                VideoViewHolder v = (VideoViewHolder) holder;

                v.tvRank.setText(String.valueOf(position));
                v.tvTitle.setText(item.title);
                v.tvChannel.setText(item.channel);
                v.tvViews.setText("👁️ " + item.views);
                v.tvLikes.setText("👍 " + item.likes);
                v.tvComments.setText("💬 " + item.comments);
                v.tvCategory.setText(item.category);

                // Thumbnail caching and lazy loading
                v.ivThumbnail.setImageBitmap(null);
                Bitmap cached = imageCache.get(item.thumbUrl);
                if (cached != null) {
                    v.ivThumbnail.setImageBitmap(cached);
                } else {
                    executor.execute(() -> {
                        try {
                            InputStream in = new URL(item.thumbUrl).openStream();
                            Bitmap bmp = BitmapFactory.decodeStream(in);
                            if (bmp != null) {
                                imageCache.put(item.thumbUrl, bmp);
                                mainHandler.post(() -> {
                                    if (holder.getBindingAdapterPosition() == position) {
                                        v.ivThumbnail.setImageBitmap(bmp);
                                    }
                                });
                            }
                        } catch (Exception ignored) {}
                    });
                }

                // Show Interstitial on external navigation
                v.btnView.setOnClickListener(view -> {
                    UnityAdsManager.getInstance(TrendingVideoActivity.this).showInterstitial(TrendingVideoActivity.this, () -> {
                        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=" + item.id));
                        startActivity(intent);
                    });
                });
            }
        }

        @Override
        public int getItemCount() {
            return videoList.size() + 1; // +1 for header
        }

        class HeaderViewHolder extends RecyclerView.ViewHolder {
            final TextView tvFlag, tvCountry;
            final View btnSelectCountry;

            HeaderViewHolder(View v) {
                super(v);
                tvFlag = v.findViewById(R.id.tvCountryFlag);
                tvCountry = v.findViewById(R.id.tvCountryName);
                btnSelectCountry = v.findViewById(R.id.btnSelectCountry);
            }
        }

        class VideoViewHolder extends RecyclerView.ViewHolder {
            final ImageView ivThumbnail;
            final TextView tvRank, tvTitle, tvChannel, tvViews, tvLikes, tvComments, tvCategory;
            final MaterialButton btnView;

            VideoViewHolder(View v) {
                super(v);
                ivThumbnail = v.findViewById(R.id.ivThumbnail);
                tvRank = v.findViewById(R.id.tvRankNumber);
                tvTitle = v.findViewById(R.id.tvVideoTitle);
                tvChannel = v.findViewById(R.id.tvChannelTitle);
                tvViews = v.findViewById(R.id.tvViewsCount);
                tvLikes = v.findViewById(R.id.tvLikesCount);
                tvComments = v.findViewById(R.id.tvCommentsCount);
                tvCategory = v.findViewById(R.id.tvCategory);
                btnView = v.findViewById(R.id.btnViewVideo);
            }
        }
    }
}
