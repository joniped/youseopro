package com.youseo.pro2;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.google.android.material.card.MaterialCardView;

public class ToolsFragment extends Fragment {

    public ToolsFragment() {
        // Required empty public constructor
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_tools, container, false);
        setupClickListeners(view);
        return view;
    }

    private void setupClickListeners(View root) {
        MaterialCardView cardTagGenerator = root.findViewById(R.id.cardTagGenerator);
        MaterialCardView cardTrendingVideo = root.findViewById(R.id.cardTrendingVideo);
        MaterialCardView cardThumbnailDownloader = root.findViewById(R.id.cardThumbnailDownloader);
        MaterialCardView cardKeywordResearch = root.findViewById(R.id.cardKeywordResearch);
        MaterialCardView cardChannelDetails = root.findViewById(R.id.cardChannelDetails);
        MaterialCardView cardContentGenerator = root.findViewById(R.id.cardContentGenerator);
        MaterialCardView cardContentExtractor = root.findViewById(R.id.cardContentExtractor);
        MaterialCardView cardRankChecker = root.findViewById(R.id.cardRankChecker);

        cardTagGenerator.setOnClickListener(v -> 
            startActivity(new Intent(requireActivity(), TagGeneratorActivity.class))
        );

        cardTrendingVideo.setOnClickListener(v -> 
            startActivity(new Intent(requireActivity(), TrendingVideoActivity.class))
        );

        cardThumbnailDownloader.setOnClickListener(v -> 
            startActivity(new Intent(requireActivity(), ThumbnailDownloaderActivity.class))
        );

        cardKeywordResearch.setOnClickListener(v -> 
            startActivity(new Intent(requireActivity(), KeywordResearchActivity.class))
        );

        cardChannelDetails.setOnClickListener(v -> 
            startActivity(new Intent(requireActivity(), ChannelDetailsActivity.class))
        );

        cardContentGenerator.setOnClickListener(v -> 
            startActivity(new Intent(requireActivity(), ContentGeneratorActivity.class))
        );

        cardContentExtractor.setOnClickListener(v -> 
            startActivity(new Intent(requireActivity(), ContentExtractorActivity.class))
        );

        cardRankChecker.setOnClickListener(v -> 
            startActivity(new Intent(requireActivity(), RankCheckerActivity.class))
        );
    }
}
