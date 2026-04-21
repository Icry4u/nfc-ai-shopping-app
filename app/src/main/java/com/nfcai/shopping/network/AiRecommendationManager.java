package com.nfcai.shopping.network;

import android.content.Context;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Manages product alternative recommendations.
 * Primary: Groq AI (llama-3.3-70b-versatile, free).
 * Fallback: Cached results from previous Groq calls.
 * No cache: Returns error — UI shows "Requires internet" + retry button.
 */
public class AiRecommendationManager {

    private static final String TAG = "AiRecommendation";

    private Context context;
    private String currentLang = "en";
    private final GroqClient groqClient = new GroqClient();
    private final Executor executor = Executors.newSingleThreadExecutor();
    private RecommendationCache cache;

    public static class Recommendation {
        public String name;     // English brand name
        public String nameAr;   // Arabic product description
        public String reason;
        public int matchPercent;
        public int weightGrams;
        public float calories;
        public float protein;
        public float carbs;
        public float fat;
        public String ingredients;
        public String ingredientsAr;

        public Recommendation() {}

        public Recommendation(String name, String nameAr, String reason, int matchPercent) {
            this.name = name;
            this.nameAr = nameAr;
            this.reason = reason;
            this.matchPercent = matchPercent;
        }
    }

    public interface RecommendationCallback {
        void onSuccess(List<Recommendation> recommendations);
        void onError(String message);
    }

    public void setLanguage(String lang) {
        this.currentLang = lang;
    }

    public void setContext(Context context) {
        this.context = context;
        this.cache = new RecommendationCache(context);
    }

    public void getRecommendations(String productName, String ingredients, String allergens,
                                   String userDietaryProfile, float calories, float fat,
                                   RecommendationCallback callback) {

        Log.d(TAG, "Requesting recommendations for: " + productName);

        // Run network call on background thread
        executor.execute(() -> groqClient.getRecommendations(
                productName, ingredients, allergens, userDietaryProfile, currentLang,
                calories, fat,
                new GroqClient.GroqCallback() {
                    @Override
                    public void onSuccess(List<Recommendation> recommendations) {
                        if (recommendations.isEmpty()) {
                            // Groq returned empty — try cache
                            serveCacheOrError(productName, callback);
                        } else {
                            Log.d(TAG, "Groq returned " + recommendations.size() + " recommendations");
                            // Cache for offline use
                            if (cache != null) {
                                cache.put(productName, recommendations);
                            }
                            callback.onSuccess(recommendations);
                        }
                    }

                    @Override
                    public void onError(String message) {
                        Log.w(TAG, "Groq failed: " + message);
                        // Try cache, otherwise error
                        serveCacheOrError(productName, callback);
                    }
                }
        ));
    }

    /**
     * Try serving from cache. If no cache, return error.
     */
    private void serveCacheOrError(String productName, RecommendationCallback callback) {
        if (cache != null) {
            List<Recommendation> cached = cache.get(productName);
            if (cached != null && !cached.isEmpty()) {
                Log.d(TAG, "Serving cached recommendations for: " + productName);
                callback.onSuccess(cached);
                return;
            }
        }
        callback.onError("no_internet");
    }
}
