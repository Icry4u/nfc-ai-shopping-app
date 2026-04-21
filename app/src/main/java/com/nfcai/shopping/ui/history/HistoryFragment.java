package com.nfcai.shopping.ui.history;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.nfcai.shopping.R;
import com.nfcai.shopping.data.entity.Product;
import com.nfcai.shopping.data.entity.ScanHistory;
import com.nfcai.shopping.model.HistoryViewModel;
import com.nfcai.shopping.ui.adapter.HistoryAdapter;
import com.nfcai.shopping.util.PreferencesManager;
import com.nfcai.shopping.util.TutorialManager;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.concurrent.Executors;

/**
 * History screen fragment.
 * Shows all scan history with filter chips (All, Allergens, Safe, Today).
 */
public class HistoryFragment extends Fragment {

    private HistoryViewModel viewModel;
    private HistoryAdapter adapter;
    private View noHistoryText;
    private RecyclerView historyRecycler;
    private List<HistoryAdapter.HistoryItem> allItems = new ArrayList<>();
    private String currentFilter = "all";

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_history, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(HistoryViewModel.class);

        noHistoryText = view.findViewById(R.id.no_history_text);
        historyRecycler = view.findViewById(R.id.history_recycler);

        // Clear history button
        MaterialButton clearButton = view.findViewById(R.id.clear_history_button);
        clearButton.setOnClickListener(v -> {
            new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle(R.string.clear_history_title)
                    .setMessage(R.string.clear_history_message)
                    .setPositiveButton(R.string.confirm, (dialog, which) -> {
                        viewModel.clearHistory();
                        allItems.clear();
                        adapter.submitList(new ArrayList<>());
                        noHistoryText.setVisibility(View.VISIBLE);
                        historyRecycler.setVisibility(View.GONE);
                    })
                    .setNegativeButton(R.string.btn_cancel, null)
                    .show();
        });

        // Filter chips
        Chip chipAll = view.findViewById(R.id.chip_all);
        Chip chipAllergens = view.findViewById(R.id.chip_allergens);
        Chip chipSafe = view.findViewById(R.id.chip_safe);
        Chip chipToday = view.findViewById(R.id.chip_today);

        // Set up RecyclerView
        adapter = new HistoryAdapter(productId -> {
            Bundle args = new Bundle();
            args.putInt("productId", productId);
            Navigation.findNavController(view).navigate(R.id.action_history_to_productDetail, args);
        });
        historyRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        historyRecycler.setAdapter(adapter);

        // Observe history
        viewModel.getAllHistory().observe(getViewLifecycleOwner(), scans -> {
            if (scans == null || scans.isEmpty()) {
                noHistoryText.setVisibility(View.VISIBLE);
                historyRecycler.setVisibility(View.GONE);
                return;
            }

            noHistoryText.setVisibility(View.GONE);
            historyRecycler.setVisibility(View.VISIBLE);

            // Load product data for each scan on background thread
            Executors.newSingleThreadExecutor().execute(() -> {
                List<HistoryAdapter.HistoryItem> items = new ArrayList<>();
                for (ScanHistory scan : scans) {
                    Product product = viewModel.getProductByIdSync(scan.productId);
                    if (product != null) {
                        items.add(new HistoryAdapter.HistoryItem(scan, product));
                    }
                }
                allItems = items;
                if (isAdded() && getView() != null) {
                    getView().post(() -> {
                        if (isAdded()) applyFilter(currentFilter);
                    });
                }
            });
        });

        // Filter chip click listeners
        chipAll.setOnClickListener(v -> { currentFilter = "all"; applyFilter("all"); });
        chipAllergens.setOnClickListener(v -> { currentFilter = "allergens"; applyFilter("allergens"); });
        chipSafe.setOnClickListener(v -> { currentFilter = "safe"; applyFilter("safe"); });
        chipToday.setOnClickListener(v -> { currentFilter = "today"; applyFilter("today"); });

        // Show spotlight tutorial on first visit
        PreferencesManager prefs = new PreferencesManager(requireContext());
        TutorialManager.showHistoryTutorial(requireActivity(), view, prefs);
    }

    /**
     * Apply filter to history list.
     */
    private void applyFilter(String filter) {
        List<HistoryAdapter.HistoryItem> filtered = new ArrayList<>();

        for (HistoryAdapter.HistoryItem item : allItems) {
            switch (filter) {
                case "allergens":
                    if (item.product.allergens != null && !item.product.allergens.isEmpty()) {
                        filtered.add(item);
                    }
                    break;
                case "safe":
                    if (item.product.allergens == null || item.product.allergens.isEmpty()) {
                        filtered.add(item);
                    }
                    break;
                case "today":
                    Calendar today = Calendar.getInstance();
                    Calendar scanDate = Calendar.getInstance();
                    scanDate.setTimeInMillis(item.scan.scannedAt);
                    if (today.get(Calendar.YEAR) == scanDate.get(Calendar.YEAR)
                            && today.get(Calendar.DAY_OF_YEAR) == scanDate.get(Calendar.DAY_OF_YEAR)) {
                        filtered.add(item);
                    }
                    break;
                default: // "all"
                    filtered.add(item);
                    break;
            }
        }

        adapter.submitList(filtered);

        if (filtered.isEmpty()) {
            noHistoryText.setVisibility(View.VISIBLE);
            historyRecycler.setVisibility(View.GONE);
        } else {
            noHistoryText.setVisibility(View.GONE);
            historyRecycler.setVisibility(View.VISIBLE);
        }
    }
}
