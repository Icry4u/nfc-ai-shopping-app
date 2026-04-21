package com.nfcai.shopping.ui.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.nfcai.shopping.R;
import com.nfcai.shopping.data.entity.Product;
import com.nfcai.shopping.data.entity.ScanHistory;
import com.nfcai.shopping.model.HomeViewModel;
import com.nfcai.shopping.util.PreferencesManager;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

/**
 * Adapter for recent scans RecyclerView on the home screen.
 * Loads product data on a background thread to avoid observeForever leaks.
 */
public class RecentScanAdapter extends RecyclerView.Adapter<RecentScanAdapter.ViewHolder> {

    private List<ScanHistory> scans = new ArrayList<>();
    private HomeViewModel viewModel;
    private final OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(int productId);
    }

    public RecentScanAdapter(OnItemClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<ScanHistory> newScans, HomeViewModel vm) {
        this.scans = newScans;
        this.viewModel = vm;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_recent_scan, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ScanHistory scan = scans.get(position);

        // Load product data on background thread, bind on main thread
        if (viewModel != null) {
            Executors.newSingleThreadExecutor().execute(() -> {
                Product product = viewModel.getProductByIdSync(scan.productId);
                if (product != null) {
                    holder.itemView.post(() -> holder.bind(product, scan, listener));
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return scans.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView emojiText, nameText, timeText, badgeText;

        ViewHolder(View itemView) {
            super(itemView);
            emojiText = itemView.findViewById(R.id.item_emoji);
            nameText = itemView.findViewById(R.id.item_name);
            timeText = itemView.findViewById(R.id.item_time);
            badgeText = itemView.findViewById(R.id.item_badge);
        }

        void bind(Product product, ScanHistory scan, OnItemClickListener listener) {
            String lang = new PreferencesManager(itemView.getContext()).getLanguage();
            boolean isAr = "ar".equals(lang);

            emojiText.setText(product.imageEmoji);
            nameText.setText(product.getLocalizedName(lang));
            timeText.setText(getTimeAgo(scan.scannedAt, isAr));

            if (product.allergens != null && !product.allergens.isEmpty()) {
                badgeText.setText(itemView.getContext().getString(R.string.badge_allergen));
                badgeText.setBackgroundResource(R.drawable.bg_chip_allergen);
                badgeText.setTextColor(itemView.getContext().getColor(R.color.allergen_red));
            } else {
                badgeText.setText(itemView.getContext().getString(R.string.badge_safe));
                badgeText.setBackgroundResource(R.drawable.bg_chip_safe);
                badgeText.setTextColor(itemView.getContext().getColor(R.color.safe_green));
            }

            itemView.setOnClickListener(v -> listener.onItemClick(product.id));
        }

        private String getTimeAgo(long timestamp, boolean isAr) {
            long diff = System.currentTimeMillis() - timestamp;
            long minutes = diff / (1000 * 60);
            long hours = diff / (1000 * 60 * 60);
            long days = diff / (1000 * 60 * 60 * 24);

            Context ctx = itemView.getContext();
            if (minutes < 1) return ctx.getString(R.string.time_just_now);
            if (minutes < 60) return ctx.getString(R.string.time_minutes_ago, (int) minutes);
            if (hours < 24) return ctx.getString(R.string.time_hours_ago, (int) hours);
            return ctx.getString(R.string.time_days_ago, (int) days);
        }
    }
}
