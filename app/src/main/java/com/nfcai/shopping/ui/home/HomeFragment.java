package com.nfcai.shopping.ui.home;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.view.inputmethod.EditorInfo;
import android.widget.ImageView;
import android.widget.TextView;

import com.google.android.material.textfield.TextInputEditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.nfcai.shopping.R;
import com.nfcai.shopping.model.HomeViewModel;
import com.nfcai.shopping.ui.MainActivity;
import com.nfcai.shopping.ui.adapter.RecentScanAdapter;
import com.nfcai.shopping.util.PreferencesManager;
import com.nfcai.shopping.util.TutorialManager;

/**
 * Home screen fragment.
 * Shows NFC status, scan instructions, and recent scan history.
 * NFC is always listening via foreground dispatch — no scan button needed.
 */
public class HomeFragment extends Fragment {

    private HomeViewModel homeViewModel;
    private RecentScanAdapter adapter;
    private TextView welcomeText;
    private ImageView nfcIcon;
    private View noScansText;
    private RecyclerView recentScansRecycler;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Get shared ViewModel (activity-scoped for NFC communication)
        homeViewModel = new ViewModelProvider(requireActivity()).get(HomeViewModel.class);

        // Bind views
        welcomeText = view.findViewById(R.id.welcome_text);
        nfcIcon = view.findViewById(R.id.nfc_icon);
        noScansText = view.findViewById(R.id.no_scans_text);
        recentScansRecycler = view.findViewById(R.id.recent_scans_recycler);

        // Set greeting
        PreferencesManager prefs = new PreferencesManager(requireContext());
        welcomeText.setText(getString(R.string.welcome_message, prefs.getUserName()));

        // Set up search bar
        TextInputEditText searchEditText = view.findViewById(R.id.search_edit_text);
        searchEditText.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                String query = searchEditText.getText() != null ? searchEditText.getText().toString().trim() : "";
                if (!query.isEmpty()) {
                    homeViewModel.searchProductByName(query);
                    searchEditText.setText("");
                }
                return true;
            }
            return false;
        });


        // Set up NFC status
        updateNfcStatus();

        // Animate NFC icon with pulse effect
        startNfcPulse();

        // Simulate NFC button — lets user test NFC flow on emulator without NFC hardware
        MaterialButton simulateButton = view.findViewById(R.id.simulate_nfc_button);
        simulateButton.setOnClickListener(v -> showSimulateDialog());

        // Set up recent scans RecyclerView
        adapter = new RecentScanAdapter(productId -> {
            // Navigate to product detail
            Bundle args = new Bundle();
            args.putInt("productId", productId);
            Navigation.findNavController(view).navigate(R.id.action_home_to_productDetail, args);
        });
        recentScansRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        recentScansRecycler.setAdapter(adapter);

        // Observe recent scans
        homeViewModel.getRecentScans().observe(getViewLifecycleOwner(), scans -> {
            if (scans == null || scans.isEmpty()) {
                noScansText.setVisibility(View.VISIBLE);
                recentScansRecycler.setVisibility(View.GONE);
            } else {
                noScansText.setVisibility(View.GONE);
                recentScansRecycler.setVisibility(View.VISIBLE);
                adapter.submitList(scans, homeViewModel);
            }
        });

        // Observe NFC scan results — navigate to product detail
        homeViewModel.getScannedProduct().observe(getViewLifecycleOwner(), product -> {
            if (product != null) {
                playScanSound(true);
                Bundle args = new Bundle();
                args.putInt("productId", product.id);
                Navigation.findNavController(view).navigate(R.id.action_home_to_productDetail, args);
                homeViewModel.clearScannedProduct();
            }
        });

        // Observe search not found — show Snackbar
        homeViewModel.getSearchNotFound().observe(getViewLifecycleOwner(), notFound -> {
            if (notFound != null && notFound) {
                Snackbar.make(view, R.string.search_not_found, Snackbar.LENGTH_SHORT).show();
                homeViewModel.clearSearchNotFound();
            }
        });

        // Observe scan errors — show Snackbar with tag ID + error sound
        homeViewModel.getScanError().observe(getViewLifecycleOwner(), tagId -> {
            if (tagId != null) {
                playScanSound(false);
                Snackbar.make(view, getString(R.string.product_not_found, tagId),
                        Snackbar.LENGTH_LONG).show();
                homeViewModel.clearScanError();
            }
        });

        // Show spotlight tutorial on first launch
        TutorialManager.showHomeTutorial(requireActivity(), view, prefs);
    }

    @Override
    public void onResume() {
        super.onResume();
        updateNfcStatus();
    }

    private void updateNfcStatus() {
        // NFC status indicator removed from UI
    }

    /**
     * Play scan sound + vibration. Success = ascending chime, Error = descending tone.
     */
    private void playScanSound(boolean success) {
        try {
            android.media.MediaPlayer mp = android.media.MediaPlayer.create(requireContext(),
                    success ? R.raw.scan_success : R.raw.scan_error);
            if (mp != null) {
                mp.setOnCompletionListener(android.media.MediaPlayer::release);
                mp.start();
            }
        } catch (Exception e) { /* ignore */ }

        try {
            android.os.Vibrator vibrator = (android.os.Vibrator)
                    requireContext().getSystemService(Context.VIBRATOR_SERVICE);
            if (vibrator != null && vibrator.hasVibrator()) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    long duration = success ? 150 : 300;
                    vibrator.vibrate(android.os.VibrationEffect.createOneShot(duration,
                            android.os.VibrationEffect.DEFAULT_AMPLITUDE));
                } else {
                    vibrator.vibrate(success ? 150 : 300);
                }
            }
        } catch (Exception e) { /* ignore */ }
    }

    private void startNfcPulse() {
        Animation pulse = AnimationUtils.loadAnimation(requireContext(), R.anim.pulse);
        nfcIcon.startAnimation(pulse);
    }

    /**
     * Show dialog to simulate an NFC tag scan for emulator testing.
     * Lists all seed products so user can pick one to "scan".
     */
    private void showSimulateDialog() {
        String[] productNames = getResources().getStringArray(R.array.simulate_product_names);

        String[] tagIds = {
                "04A1B2C3D4E5",
                "04B2C3D4E5F6",
                "04C3D4E5F6A7",
                "04D4E5F6A7B8",
                "04E5F6A7B8C9",
                "04F6A7B8C9D0",
                "04A7B8C9D0E1",
                "04B8C9D0E1F2",
                "04C9D0E1F2A3",
                "04D0E1F2A3B4",
                "04E1F2A3B4C5",
                "04F2A3B4C5D6",
                "04A3B4C5D6E7",
                "04B4C5D6E7F8",
                "04C5D6E7F8A9"
        };

        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.simulate_dialog_title)
                .setItems(productNames, (dialog, which) -> {
                    homeViewModel.lookupProductByTagId(tagIds[which]);
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

}
