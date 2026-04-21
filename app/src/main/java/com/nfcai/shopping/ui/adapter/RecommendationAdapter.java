package com.nfcai.shopping.ui.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.nfcai.shopping.R;
import com.nfcai.shopping.network.AiRecommendationManager;
import com.nfcai.shopping.util.TashkeelHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapter for AI recommendation items in ProductDetailFragment.
 * Items are clickable — tapping navigates to the alternative product if available.
 */
public class RecommendationAdapter extends RecyclerView.Adapter<RecommendationAdapter.ViewHolder> {

    private List<AiRecommendationManager.Recommendation> recommendations = new ArrayList<>();
    private OnRecommendationClickListener listener;

    public interface OnRecommendationClickListener {
        void onRecommendationClick(AiRecommendationManager.Recommendation recommendation);
    }

    public void setOnRecommendationClickListener(OnRecommendationClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<AiRecommendationManager.Recommendation> newList) {
        this.recommendations = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_recommendation, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AiRecommendationManager.Recommendation rec = recommendations.get(position);
        holder.bind(rec, listener);
    }

    @Override
    public int getItemCount() {
        return recommendations.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView nameText, nameArText, reasonText, matchText;
        ProgressBar matchBar;

        ViewHolder(View itemView) {
            super(itemView);
            nameText   = itemView.findViewById(R.id.rec_name);
            nameArText = itemView.findViewById(R.id.rec_name_ar);
            reasonText = itemView.findViewById(R.id.rec_reason);
            matchText  = itemView.findViewById(R.id.rec_match_percent);
            matchBar   = itemView.findViewById(R.id.rec_match_bar);
        }

        void bind(AiRecommendationManager.Recommendation rec, OnRecommendationClickListener listener) {
            Context ctx = itemView.getContext();
            nameText.setText(rec.name);
            if (rec.nameAr != null && !rec.nameAr.isEmpty()) {
                nameArText.setText(TashkeelHelper.strip(rec.nameAr));
                nameArText.setVisibility(View.VISIBLE);
            } else {
                nameArText.setVisibility(View.GONE);
            }
            reasonText.setText(TashkeelHelper.strip(rec.reason));
            matchText.setText(ctx.getString(R.string.match_percent, rec.matchPercent));
            matchBar.setProgress(rec.matchPercent);

            if (listener != null) {
                itemView.setOnClickListener(v -> listener.onRecommendationClick(rec));
            }
        }
    }
}
