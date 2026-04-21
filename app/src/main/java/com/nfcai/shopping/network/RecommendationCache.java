package com.nfcai.shopping.network;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Caches AI recommendations per product in SharedPreferences as JSON.
 * Used as offline fallback when Groq is unreachable.
 */
public class RecommendationCache {

    private static final String TAG = "RecCache";
    private static final String PREFS_NAME = "recommendation_cache";
    private final SharedPreferences prefs;

    public RecommendationCache(Context context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Save recommendations for a product.
     */
    public void put(String productName, List<AiRecommendationManager.Recommendation> recs) {
        if (productName == null || recs == null || recs.isEmpty()) return;
        try {
            JSONArray arr = new JSONArray();
            for (AiRecommendationManager.Recommendation rec : recs) {
                JSONObject obj = new JSONObject();
                obj.put("name", rec.name);
                obj.put("nameAr", rec.nameAr);
                obj.put("reason", rec.reason);
                obj.put("matchPercent", rec.matchPercent);
                obj.put("weightGrams", rec.weightGrams);
                obj.put("calories", rec.calories);
                obj.put("protein", rec.protein);
                obj.put("carbs", rec.carbs);
                obj.put("fat", rec.fat);
                obj.put("ingredients", rec.ingredients);
                obj.put("ingredientsAr", rec.ingredientsAr);
                arr.put(obj);
            }
            prefs.edit().putString(cacheKey(productName), arr.toString()).apply();
            Log.d(TAG, "Cached " + recs.size() + " recs for: " + productName);
        } catch (Exception e) {
            Log.e(TAG, "Cache write failed: " + e.getMessage());
        }
    }

    /**
     * Get cached recommendations for a product. Returns null if not cached.
     */
    public List<AiRecommendationManager.Recommendation> get(String productName) {
        if (productName == null) return null;
        String json = prefs.getString(cacheKey(productName), null);
        if (json == null) return null;
        try {
            JSONArray arr = new JSONArray(json);
            List<AiRecommendationManager.Recommendation> recs = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                AiRecommendationManager.Recommendation rec =
                        new AiRecommendationManager.Recommendation(
                                obj.optString("name", ""),
                                obj.optString("nameAr", ""),
                                obj.optString("reason", ""),
                                obj.optInt("matchPercent", 80));
                rec.weightGrams = obj.optInt("weightGrams", 0);
                rec.calories = (float) obj.optDouble("calories", 0);
                rec.protein = (float) obj.optDouble("protein", 0);
                rec.carbs = (float) obj.optDouble("carbs", 0);
                rec.fat = (float) obj.optDouble("fat", 0);
                rec.ingredients = obj.optString("ingredients", "");
                rec.ingredientsAr = obj.optString("ingredientsAr", "");
                recs.add(rec);
            }
            Log.d(TAG, "Cache hit for: " + productName + " (" + recs.size() + " recs)");
            return recs;
        } catch (Exception e) {
            Log.e(TAG, "Cache read failed: " + e.getMessage());
            return null;
        }
    }

    private String cacheKey(String productName) {
        return "recs_" + productName.toLowerCase().trim().replace(" ", "_");
    }
}
