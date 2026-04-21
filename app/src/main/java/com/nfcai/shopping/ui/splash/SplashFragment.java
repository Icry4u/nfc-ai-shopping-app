package com.nfcai.shopping.ui.splash;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.nfcai.shopping.R;

/**
 * Animated splash screen with app logo reveal, ripple effect, and text fade-in.
 * Tap anywhere to skip. Auto-navigates after ~4 seconds.
 */
public class SplashFragment extends Fragment {

    private boolean hasNavigated = false;
    private AnimatorSet masterAnimation;
    private AnimatorSet pulseAnimation;
    private final Handler autoNavHandler = new Handler(Looper.getMainLooper());

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_splash, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Skip splash if launched via NFC intent (app was in background)
        if (requireActivity().getIntent() != null) {
            String action = requireActivity().getIntent().getAction();
            if (android.nfc.NfcAdapter.ACTION_TAG_DISCOVERED.equals(action)
                    || android.nfc.NfcAdapter.ACTION_NDEF_DISCOVERED.equals(action)
                    || android.nfc.NfcAdapter.ACTION_TECH_DISCOVERED.equals(action)) {
                navigateNext(view);
                return;
            }
        }

        // Tap anywhere to skip
        view.setOnClickListener(v -> navigateNext(view));

        View ring = view.findViewById(R.id.splash_ring);
        View circle = view.findViewById(R.id.splash_circle);
        View icon = view.findViewById(R.id.splash_icon);
        View title = view.findViewById(R.id.splash_title);
        View subtitle = view.findViewById(R.id.splash_subtitle);
        View university = view.findViewById(R.id.splash_university);

        // Start all elements invisible and scaled down
        icon.setScaleX(0.3f);
        icon.setScaleY(0.3f);
        circle.setScaleX(0.5f);
        circle.setScaleY(0.5f);
        ring.setScaleX(0.3f);
        ring.setScaleY(0.3f);
        title.setTranslationY(30f);
        subtitle.setTranslationY(20f);

        // === Phase 1: Icon appears with overshoot bounce (0ms) ===
        AnimatorSet iconReveal = new AnimatorSet();
        iconReveal.playTogether(
                ObjectAnimator.ofFloat(icon, "alpha", 0f, 1f),
                ObjectAnimator.ofFloat(icon, "scaleX", 0.3f, 1f),
                ObjectAnimator.ofFloat(icon, "scaleY", 0.3f, 1f)
        );
        iconReveal.setDuration(900);
        iconReveal.setInterpolator(new OvershootInterpolator(1.5f));

        // === Phase 2: Circle pulse expands behind icon (300ms delay) ===
        AnimatorSet circleExpand = new AnimatorSet();
        circleExpand.playTogether(
                ObjectAnimator.ofFloat(circle, "alpha", 0f, 1f),
                ObjectAnimator.ofFloat(circle, "scaleX", 0.5f, 1f),
                ObjectAnimator.ofFloat(circle, "scaleY", 0.5f, 1f)
        );
        circleExpand.setDuration(700);
        circleExpand.setInterpolator(new DecelerateInterpolator());
        circleExpand.setStartDelay(300);

        // === Phase 3: Outer ring ripple (600ms delay) ===
        AnimatorSet ringExpand = new AnimatorSet();
        ringExpand.playTogether(
                ObjectAnimator.ofFloat(ring, "alpha", 0f, 0.7f),
                ObjectAnimator.ofFloat(ring, "scaleX", 0.3f, 1.2f),
                ObjectAnimator.ofFloat(ring, "scaleY", 0.3f, 1.2f)
        );
        ringExpand.setDuration(900);
        ringExpand.setInterpolator(new DecelerateInterpolator(1.5f));
        ringExpand.setStartDelay(600);

        // === Phase 4: Title slides up + fades in (1000ms delay) ===
        AnimatorSet titleReveal = new AnimatorSet();
        titleReveal.playTogether(
                ObjectAnimator.ofFloat(title, "alpha", 0f, 1f),
                ObjectAnimator.ofFloat(title, "translationY", 30f, 0f)
        );
        titleReveal.setDuration(600);
        titleReveal.setInterpolator(new DecelerateInterpolator());
        titleReveal.setStartDelay(1000);

        // === Phase 5: Subtitle slides up + fades in (1400ms delay) ===
        AnimatorSet subtitleReveal = new AnimatorSet();
        subtitleReveal.playTogether(
                ObjectAnimator.ofFloat(subtitle, "alpha", 0f, 1f),
                ObjectAnimator.ofFloat(subtitle, "translationY", 20f, 0f)
        );
        subtitleReveal.setDuration(600);
        subtitleReveal.setInterpolator(new DecelerateInterpolator());
        subtitleReveal.setStartDelay(1400);

        // === Phase 6: University fades in at bottom (1800ms delay) ===
        ObjectAnimator uniReveal = ObjectAnimator.ofFloat(university, "alpha", 0f, 1f);
        uniReveal.setDuration(500);
        uniReveal.setStartDelay(1800);

        // === Play all phases together (delays handle sequencing) ===
        masterAnimation = new AnimatorSet();
        masterAnimation.playTogether(
                iconReveal, circleExpand, ringExpand,
                titleReveal, subtitleReveal, uniReveal
        );

        // === After main animation: repeating ring pulse ===
        masterAnimation.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (!isAdded() || hasNavigated) return;
                startPulseLoop(ring);
            }
        });

        masterAnimation.start();

        // === Auto-navigate after 4.5 seconds ===
        autoNavHandler.postDelayed(() -> navigateNext(view), 4500);
    }

    private void startPulseLoop(View ring) {
        if (!isAdded() || hasNavigated) return;

        pulseAnimation = new AnimatorSet();
        pulseAnimation.playTogether(
                ObjectAnimator.ofFloat(ring, "scaleX", 1.2f, 1.4f),
                ObjectAnimator.ofFloat(ring, "scaleY", 1.2f, 1.4f),
                ObjectAnimator.ofFloat(ring, "alpha", 0.7f, 0f)
        );
        pulseAnimation.setDuration(1000);
        pulseAnimation.setInterpolator(new AccelerateDecelerateInterpolator());
        pulseAnimation.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator a) {
                if (!isAdded() || hasNavigated) return;
                ring.setScaleX(1.2f);
                ring.setScaleY(1.2f);
                ring.setAlpha(0.7f);
                startPulseLoop(ring);
            }
        });
        pulseAnimation.start();
    }

    private void navigateNext(View view) {
        if (hasNavigated || !isAdded() || view == null) return;
        hasNavigated = true;

        autoNavHandler.removeCallbacksAndMessages(null);
        if (masterAnimation != null && masterAnimation.isRunning()) {
            masterAnimation.cancel();
        }
        if (pulseAnimation != null && pulseAnimation.isRunning()) {
            pulseAnimation.cancel();
        }

        try {
            Navigation.findNavController(view).navigate(R.id.action_splash_to_welcome);
        } catch (Exception e) {
            // Already navigated
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        autoNavHandler.removeCallbacksAndMessages(null);
        if (masterAnimation != null) masterAnimation.cancel();
        if (pulseAnimation != null) pulseAnimation.cancel();
    }
}
