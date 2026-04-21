package com.nfcai.shopping.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.nfcai.shopping.R;
import com.nfcai.shopping.data.entity.Product;
import com.nfcai.shopping.data.entity.ScanHistory;
import com.nfcai.shopping.util.PreferencesManager;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Adapter for history screen RecyclerView.
 * Shows scan history items with product info and timestamp.
 */
public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {

    /**
     * Combined data class holding scan history joined with product data.
     */
    public static class HistoryItem {
        public ScanHistory scan;
        public Product product;

        public HistoryItem(ScanHistory scan, Product product) {
            this.scan = scan;
            this.product = product;
        }
    }

    private List<HistoryItem> items = new ArrayList<>();
    private final OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(int productId);
    }

    public HistoryAdapter(OnItemClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<HistoryItem> newItems) {
        this.items = newItems;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_history, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        HistoryItem item = items.get(position);
        holder.bind(item, listener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView emojiText, nameText, dateText, badgeText;

        ViewHolder(View itemView) {
            super(itemView);
            emojiText = itemView.findViewById(R.id.history_emoji);
            nameText = itemView.findViewById(R.id.history_name);
            dateText = itemView.findViewById(R.id.history_date);
            badgeText = itemView.findViewById(R.id.history_badge);
        }

        void bind(HistoryItem item, OnItemClickListener listener) {
            Product product = item.product;
            ScanHistory scan = item.scan;
            String lang = new PreferencesManager(itemView.getContext()).getLanguage();
            boolean isAr = "ar".equals(lang);

            emojiText.setText(product.imageEmoji);
            nameText.setText(product.getLocalizedName(lang));

            // Format date with correct locale
            Locale dateLocale = isAr ? new Locale("ar") : Locale.US;
            SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy  HH:mm", dateLocale);
            dateText.setText(sdf.format(new Date(scan.scannedAt)));

            // Allergen badge — use string resources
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
    }
}
