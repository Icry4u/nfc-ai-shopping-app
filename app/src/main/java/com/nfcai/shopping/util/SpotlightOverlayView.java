package com.nfcai.shopping.util;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.ScrollView;
import androidx.core.widget.NestedScrollView;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;
import com.nfcai.shopping.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Custom spotlight overlay that dims the screen and highlights a target view
 * with a rounded-rect cutout and a tooltip card.
 */
public class SpotlightOverlayView extends FrameLayout {

    private static final int OVERLAY_COLOR = 0xCC000000; // 80% black
    private static final int ANIM_DURATION = 350;
    private static final float CORNER_RADIUS_DP = 16f;
    private static final float PADDING_DP = 12f;

    private final Paint overlayPaint;
    private final Paint clearPaint;
    private final RectF spotlightRect = new RectF();
    private final RectF currentRect = new RectF();
    private float cornerRadius;
    private float spotPadding;

    private final List<Step> steps = new ArrayList<>();
    private int currentStep = -1;
    private boolean currentIsCircle = false;

    // Tooltip views
    private LinearLayout tooltipContainer;
    private TextView titleText;
    private TextView descText;
    private TextView stepIndicator;
    private MaterialButton nextButton;
    private MaterialButton skipButton;

    private OnTutorialCompleteListener completeListener;

    public static class Step {
        View target;
        String title;
        String description;
        boolean circle; // true = circular spotlight, false = rounded rect

        public Step(View target, String title, String description, boolean circle) {
            this.target = target;
            this.title = title;
            this.description = description;
            this.circle = circle;
        }
    }

    public interface OnTutorialCompleteListener {
        void onComplete();
    }

    public SpotlightOverlayView(Context context) {
        super(context);
        setWillNotDraw(false);
        setLayerType(LAYER_TYPE_HARDWARE, null);
        setClickable(true);
        setFocusable(true);

        cornerRadius = dpToPx(CORNER_RADIUS_DP);
        spotPadding = dpToPx(PADDING_DP);

        overlayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        overlayPaint.setColor(OVERLAY_COLOR);

        clearPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        clearPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));

        buildTooltip(context);
    }

    private void buildTooltip(Context context) {
        tooltipContainer = new LinearLayout(context);
        tooltipContainer.setOrientation(LinearLayout.VERTICAL);
        tooltipContainer.setBackgroundResource(R.drawable.bg_tooltip);
        int pad = (int) dpToPx(20);
        tooltipContainer.setPadding(pad, pad, pad, pad);
        tooltipContainer.setElevation(dpToPx(8));
        tooltipContainer.setVisibility(INVISIBLE);

        // Title
        titleText = new TextView(context);
        titleText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        titleText.setTextColor(Color.WHITE);
        titleText.setTypeface(null, android.graphics.Typeface.BOLD);
        tooltipContainer.addView(titleText);

        // Description
        descText = new TextView(context);
        descText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        descText.setTextColor(0xCCFFFFFF);
        LinearLayout.LayoutParams descParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        descParams.topMargin = (int) dpToPx(6);
        descText.setLayoutParams(descParams);
        tooltipContainer.addView(descText);

        // Button row
        LinearLayout buttonRow = new LinearLayout(context);
        buttonRow.setOrientation(LinearLayout.HORIZONTAL);
        buttonRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowParams.topMargin = (int) dpToPx(14);
        buttonRow.setLayoutParams(rowParams);

        // Step indicator
        stepIndicator = new TextView(context);
        stepIndicator.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        stepIndicator.setTextColor(0x99FFFFFF);
        LinearLayout.LayoutParams indicatorParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        stepIndicator.setLayoutParams(indicatorParams);
        buttonRow.addView(stepIndicator);

        // Skip button
        skipButton = new MaterialButton(context, null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle);
        skipButton.setText(R.string.tutorial_skip);
        skipButton.setTextColor(0xCCFFFFFF);
        skipButton.setStrokeColorResource(android.R.color.transparent);
        skipButton.setBackgroundColor(Color.TRANSPARENT);
        skipButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        skipButton.setMinHeight(0);
        skipButton.setMinimumHeight(0);
        skipButton.setInsetTop(0);
        skipButton.setInsetBottom(0);
        int btnPadH = (int) dpToPx(8);
        skipButton.setPadding(btnPadH, 0, btnPadH, 0);
        skipButton.setOnClickListener(v -> finish());
        buttonRow.addView(skipButton);

        // Next button
        nextButton = new MaterialButton(context);
        nextButton.setText(R.string.tutorial_next);
        nextButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        nextButton.setMinHeight(0);
        nextButton.setMinimumHeight(0);
        nextButton.setInsetTop(0);
        nextButton.setInsetBottom(0);
        nextButton.setCornerRadius((int) dpToPx(20));
        int nextPadH = (int) dpToPx(16);
        nextButton.setPadding(nextPadH, (int) dpToPx(6), nextPadH, (int) dpToPx(6));
        nextButton.setOnClickListener(v -> showNext());
        LinearLayout.LayoutParams nextParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nextParams.setMarginStart((int) dpToPx(8));
        nextButton.setLayoutParams(nextParams);
        buttonRow.addView(nextButton);

        tooltipContainer.addView(buttonRow);

        // Add tooltip to overlay with margins
        FrameLayout.LayoutParams tipParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        int margin = (int) dpToPx(24);
        tipParams.setMargins(margin, margin, margin, margin);
        addView(tooltipContainer, tipParams);
    }

    public void addStep(View target, String title, String description) {
        steps.add(new Step(target, title, description, false));
    }

    public void addCircleStep(View target, String title, String description) {
        steps.add(new Step(target, title, description, true));
    }

    public void setOnTutorialCompleteListener(OnTutorialCompleteListener listener) {
        this.completeListener = listener;
    }

    public void start() {
        if (steps.isEmpty()) {
            finish();
            return;
        }
        // Start with no spotlight visible
        currentRect.set(0, 0, 0, 0);
        setAlpha(0f);
        animate().alpha(1f).setDuration(250).withEndAction(() -> {
            currentStep = -1;
            showNext();
        }).start();
    }

    public void showNext() {
        currentStep++;
        if (currentStep >= steps.size()) {
            finish();
            return;
        }
        Step step = steps.get(currentStep);

        // Scroll the target into view first, then spotlight after scroll settles
        scrollTargetIntoView(step.target, () -> spotlightStep(step));
    }

    private void scrollTargetIntoView(View target, Runnable onDone) {
        ViewParent parent = target.getParent();
        while (parent != null) {
            if (parent instanceof NestedScrollView || parent instanceof ScrollView) {
                View scrollView = (View) parent;
                int[] targetLoc = new int[2];
                target.getLocationOnScreen(targetLoc);
                int[] scrollLoc = new int[2];
                scrollView.getLocationOnScreen(scrollLoc);

                int targetBottom = targetLoc[1] + target.getHeight();
                int scrollBottom = scrollLoc[1] + scrollView.getHeight();

                if (targetBottom > scrollBottom || targetLoc[1] < scrollLoc[1]) {
                    // Need to scroll — smooth scroll then wait
                    if (parent instanceof NestedScrollView) {
                        int scrollTo = target.getTop() - (scrollView.getHeight() / 2) + (target.getHeight() / 2);
                        ((NestedScrollView) parent).smoothScrollTo(0, Math.max(0, scrollTo));
                    } else {
                        int scrollTo = target.getTop() - (scrollView.getHeight() / 2) + (target.getHeight() / 2);
                        ((ScrollView) parent).smoothScrollTo(0, Math.max(0, scrollTo));
                    }
                    // Wait for scroll to finish
                    target.postDelayed(onDone, 400);
                    return;
                }
                break;
            }
            parent = parent.getParent();
        }
        // No scroll needed
        onDone.run();
    }

    private void spotlightStep(Step step) {
        // Calculate target rect in overlay coordinates
        int[] loc = new int[2];
        step.target.getLocationInWindow(loc);
        int[] overlayLoc = new int[2];
        getLocationInWindow(overlayLoc);

        currentIsCircle = step.circle;

        RectF targetRect;
        float viewX = loc[0] - overlayLoc[0];
        float viewY = loc[1] - overlayLoc[1];

        if (step.circle) {
            // Circle: compute center, use smaller of width/height to keep it tight
            float cx = viewX + step.target.getWidth() / 2f;
            float cy = viewY + step.target.getHeight() / 2f;
            float minDim = Math.min(step.target.getWidth(), step.target.getHeight());
            float radius = minDim / 2f + dpToPx(4);
            targetRect = new RectF(cx - radius, cy - radius, cx + radius, cy + radius);
        } else {
            targetRect = new RectF(
                    viewX - spotPadding,
                    viewY - spotPadding,
                    viewX + step.target.getWidth() + spotPadding,
                    viewY + step.target.getHeight() + spotPadding
            );
        }

        // Animate spotlight
        animateSpotlight(targetRect, () -> {
            // Update tooltip
            titleText.setText(step.title);
            descText.setText(step.description);
            stepIndicator.setText((currentStep + 1) + " / " + steps.size());

            boolean isLast = currentStep == steps.size() - 1;
            nextButton.setText(isLast ? R.string.tutorial_done : R.string.tutorial_next);
            skipButton.setVisibility(isLast ? GONE : VISIBLE);

            positionTooltip(targetRect);
            tooltipContainer.setVisibility(VISIBLE);
            tooltipContainer.setAlpha(0f);
            tooltipContainer.animate().alpha(1f).setDuration(200).start();
        });
    }

    private void animateSpotlight(RectF target, Runnable onDone) {
        tooltipContainer.setVisibility(INVISIBLE);

        ValueAnimator anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(ANIM_DURATION);
        anim.setInterpolator(new AccelerateDecelerateInterpolator());

        final RectF startRect = new RectF(currentRect);

        // If first step, start from center of target (expand from nothing)
        if (currentStep == 0) {
            float cx = target.centerX();
            float cy = target.centerY();
            startRect.set(cx, cy, cx, cy);
        }

        anim.addUpdateListener(animation -> {
            float t = (float) animation.getAnimatedValue();
            currentRect.set(
                    lerp(startRect.left, target.left, t),
                    lerp(startRect.top, target.top, t),
                    lerp(startRect.right, target.right, t),
                    lerp(startRect.bottom, target.bottom, t)
            );
            invalidate();
        });

        anim.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                spotlightRect.set(target);
                currentRect.set(target);
                if (onDone != null) onDone.run();
            }
        });

        anim.start();
    }

    private void positionTooltip(RectF targetRect) {
        int screenHeight = getHeight();
        float spaceBelow = screenHeight - targetRect.bottom;
        float spaceAbove = targetRect.top;

        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) tooltipContainer.getLayoutParams();
        int margin = (int) dpToPx(24);

        if (spaceBelow >= spaceAbove) {
            // Place below spotlight
            params.gravity = Gravity.TOP;
            params.topMargin = (int) targetRect.bottom + (int) dpToPx(16);
            params.bottomMargin = margin;
        } else {
            // Place above spotlight
            params.gravity = Gravity.TOP;
            params.topMargin = Math.max(margin, (int) targetRect.top - (int) dpToPx(160));
            params.bottomMargin = margin;
        }
        params.setMargins(margin, params.topMargin, margin, params.bottomMargin);
        tooltipContainer.setLayoutParams(params);
    }

    private void finish() {
        animate().alpha(0f).setDuration(250).withEndAction(() -> {
            if (getParent() instanceof ViewGroup) {
                ((ViewGroup) getParent()).removeView(this);
            }
            if (completeListener != null) {
                completeListener.onComplete();
            }
        }).start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        // Draw full overlay
        canvas.drawRect(0, 0, getWidth(), getHeight(), overlayPaint);
        // Cut out spotlight hole
        if (currentRect.width() > 0 && currentRect.height() > 0) {
            if (currentIsCircle) {
                float cx = currentRect.centerX();
                float cy = currentRect.centerY();
                float radius = currentRect.width() / 2f;
                canvas.drawCircle(cx, cy, radius, clearPaint);
            } else {
                canvas.drawRoundRect(currentRect, cornerRadius, cornerRadius, clearPaint);
            }
        }
    }

    private float dpToPx(float dp) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp,
                getResources().getDisplayMetrics());
    }

    private float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }
}
