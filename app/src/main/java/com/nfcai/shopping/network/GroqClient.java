package com.nfcai.shopping.network;

import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Groq API client for AI-powered product recommendations.
 * Uses llama-3.3-70b-versatile — free, fast, multilingual.
 */
public class GroqClient {

    private static final String TAG = "GroqClient";
    private static final String API_URL = "https://api.groq.com/openai/v1/chat/completions";
    private static final String API_KEY = "YOUR_GROQ_API_KEY"; // Replace with your key from console.groq.com
    private static final String MODEL = "llama-3.3-70b-versatile";
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private final OkHttpClient client;

    public GroqClient() {
        client = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .build();
    }

    public interface GroqCallback {
        void onSuccess(List<AiRecommendationManager.Recommendation> recommendations);
        void onError(String message);
    }

    /**
     * Request product recommendations from Groq.
     * Runs on the calling thread — call from a background thread.
     */
    public void getRecommendations(String productName, String ingredients,
                                   String allergens, String userProfile,
                                   String language, float calories, float fat,
                                   GroqCallback callback) {
        try {
            String prompt = buildPrompt(productName, ingredients, allergens, userProfile, language, calories, fat);

            JSONObject systemMsg = new JSONObject();
            systemMsg.put("role", "system");
            systemMsg.put("content", "You are a food safety assistant. You must verify EACH recommendation is safe for the customer's FULL dietary profile before including it. A wrong suggestion could cause a dangerous allergic reaction. Double-check every product against every restriction.");

            JSONObject userMsg = new JSONObject();
            userMsg.put("role", "user");
            userMsg.put("content", prompt);

            JSONArray messages = new JSONArray();
            messages.put(systemMsg);
            messages.put(userMsg);

            JSONObject body = new JSONObject();
            body.put("model", MODEL);
            body.put("messages", messages);
            body.put("temperature", 0.1);
            body.put("max_tokens", 512);

            Request request = new Request.Builder()
                    .url(API_URL)
                    .addHeader("Authorization", "Bearer " + API_KEY)
                    .addHeader("Content-Type", "application/json")
                    .post(RequestBody.create(body.toString(), JSON))
                    .build();

            try (Response response = client.newCall(request).execute()) {
                if (!response.isSuccessful() || response.body() == null) {
                    callback.onError("Groq HTTP " + response.code());
                    return;
                }

                String responseBody = response.body().string();
                Log.d(TAG, "Raw response: " + responseBody);

                List<AiRecommendationManager.Recommendation> recs = parseResponse(responseBody);
                callback.onSuccess(recs);
            }

        } catch (Exception e) {
            Log.e(TAG, "Groq error: " + e.getMessage(), e);
            callback.onError(e.getMessage());
        }
    }

    private String buildPrompt(String productName, String ingredients,
                               String allergens, String userProfile, String language,
                               float calories, float fat) {
        boolean isArabic = "ar".equals(language);
        String langInstruction = isArabic
                ? "Write the 'name' and 'reason' fields in Arabic."
                : "Write the 'name' and 'reason' fields in English.";

        boolean hasAllergens = allergens != null && !allergens.trim().isEmpty();
        boolean unhealthy = calories > 400 || fat > 25;

        StringBuilder sb = new StringBuilder();
        sb.append("You are a grocery health and allergen assistant for a shopping app in Saudi Arabia.\n");
        if (hasAllergens && unhealthy) {
            sb.append("A customer scanned a product that has allergens AND is unhealthy.\n\n");
        } else if (hasAllergens) {
            sb.append("A customer scanned a product they cannot eat due to allergens.\n\n");
        } else if (unhealthy) {
            sb.append("A customer scanned a product that is high in calories or fat. Suggest healthier alternatives.\n\n");
        } else {
            sb.append("A customer scanned a product. Suggest similar popular alternatives they might also enjoy.\n\n");
        }
        sb.append("Scanned product: ").append(productName).append("\n");
        if (hasAllergens) {
            sb.append("Allergens to avoid: ").append(allergens).append("\n");
        }
        sb.append("Nutrition per 100g: ").append(String.format("%.0f cal, %.0fg fat", calories, fat)).append("\n");
        if (userProfile != null && !userProfile.isEmpty()) {
            sb.append("Customer dietary restrictions: ").append(userProfile).append("\n");
        }
        if (ingredients != null && !ingredients.isEmpty()) {
            sb.append("Ingredients: ").append(ingredients).append("\n");
        }
        sb.append("\nRecommend 3 ALTERNATIVE PRODUCTS the customer can buy instead.\n\n");
        sb.append("RULES — breaking any rule makes your answer wrong:\n");
        sb.append("1. TYPE MATCH: Alternatives must be the SAME TYPE of product as '").append(productName).append("'.\n");
        sb.append("   - SNACK (nuts/chips/crackers) → other SNACKS only.\n");
        sb.append("   - CHOCOLATE/CANDY → other CHOCOLATE or CANDY only.\n");
        sb.append("   - MILK/YOGURT/DAIRY DRINK → dairy-alternative DRINKS or YOGURTS only.\n");
        sb.append("   - BREAD/PASTA/CEREAL → same carb category only.\n");
        sb.append("   - CHEESE → dairy-free cheese alternatives only.\n");
        sb.append("   - FROZEN (nuggets, ice cream) → same frozen food type only.\n");
        sb.append("   - NEVER suggest water, fresh fruit, vegetables, or unrelated food.\n");
        if (hasAllergens) {
            sb.append("2. NO ALLERGENS: Must NOT contain ").append(allergens).append(".\n");
            if (userProfile != null && !userProfile.isEmpty()) {
                sb.append("   ALSO the customer has these dietary restrictions: ").append(userProfile).append(".\n");
                sb.append("   Alternatives must ALSO be safe for ALL of the customer's restrictions, not just the product's allergens.\n");
            }
            sb.append("   THINK CAREFULLY before suggesting. Ask yourself: does this product ACTUALLY contain the allergen?\n");
            sb.append("   Common hidden allergens you MUST check:\n");
            sb.append("   - DAIRY/MILK hides in: chocolate, cream sauces, butter, ghee, whey, casein, lactose, cheese, yogurt, ice cream, biscuits with butter\n");
            sb.append("   - GLUTEN/WHEAT hides in: bread, pasta, cereal, biscuits, cakes, soy sauce, breadcrumbs, couscous, beer, oats (cross-contamination)\n");
            sb.append("   - TREE NUTS hide in: almond milk, cashew milk, hazelnut spread, pesto, praline, marzipan, nougat, many chocolates, baklava, granola bars\n");
            sb.append("   - PEANUTS hide in: satay sauce, some chocolates, energy bars, African/Asian sauces, peanut oil (refined is usually safe)\n");
            sb.append("   - SOY hides in: soy sauce, tofu, miso, edamame, soy lecithin (in most chocolates), vegetable protein, many processed foods\n");
            sb.append("   - EGGS hide in: mayonnaise, pasta, cakes, meringue, some breads, marshmallows, some ice creams\n");
            sb.append("   If you are NOT 100% certain the product is free of the allergen, DO NOT suggest it. A wrong suggestion could be dangerous.\n");
            // Build explicit NEVER SUGGEST list from user profile
            if (userProfile != null && !userProfile.isEmpty()) {
                sb.append("   *** NEVER SUGGEST these products because of the customer's restrictions (").append(userProfile).append("):\n");
                if (userProfile.contains("nut")) {
                    sb.append("   - BANNED: almond milk, almond breeze, cashew milk, hazelnut anything, any product with nuts/almonds/cashews/hazelnuts/walnuts/pecans\n");
                }
                if (userProfile.contains("dairy")) {
                    sb.append("   - BANNED: any product with milk, cream, cheese, butter, whey, casein, yogurt, lactose\n");
                }
                if (userProfile.contains("gluten")) {
                    sb.append("   - BANNED: any product with wheat, barley, rye, oats, breadcrumbs\n");
                }
                if (userProfile.contains("sodium") || userProfile.contains("salt")) {
                    sb.append("   - PREFER low-sodium options\n");
                }
                if (userProfile.contains("vegan")) {
                    sb.append("   - BANNED: any animal-derived product (meat, dairy, eggs, honey)\n");
                }
            }
            sb.append("   VERIFY STEP: For each of your 3 recommendations, check against this BANNED list. If ANY banned ingredient is in the product, DO NOT include it.\n");
        }
        if (!hasAllergens && userProfile != null && !userProfile.isEmpty()) {
            sb.append("2. SAFE FOR CUSTOMER: The customer has these dietary restrictions: ").append(userProfile).append(".\n");
            sb.append("   Alternatives must be safe for ALL of the customer's restrictions.\n");
        }
        if (unhealthy) {
            sb.append(hasAllergens ? "2b" : (!hasAllergens && userProfile != null && !userProfile.isEmpty() ? "2b" : "2"))
                    .append(". HEALTHIER: Alternatives must have lower calories and/or lower fat than the scanned product. Prefer products under 300 cal and under 15g fat per 100g.\n");
        }
        sb.append("3. REAL & AVAILABLE: Real named brand products (e.g. Lay's, Pringles, Oatly, Schär, Lindt) available in Saudi Arabia supermarkets.\n");
        sb.append("   Do NOT use supermarket names as brand names. Do NOT say 'Panda Seeds' or 'Lulu Chips' — those are store labels, not brands.\n");
        sb.append("4. matchPercent: 70-95, lower if uncertain about allergen safety.\n");
        sb.append("5. 'name' field: ALWAYS in English — the real brand/product name. Do NOT transliterate.\n");
        sb.append("6. 'nameAr' field: Arabic description of the product — NOT a phonetic transliteration of the English name.\n");
        sb.append("   Write a natural Arabic product description (e.g. 'حليب الشوفان غير المحلى', 'رقائق البطاطس'). Max 5 Arabic words.\n");
        sb.append("7. 'reason' field: ").append(isArabic ? "Write in Arabic." : "Write in English.").append(" Max 8 words.\n");
        sb.append("8. Include estimated nutrition: weightGrams (typical package), calories (per 100g), protein, carbs, fat (floats).\n");
        sb.append("9. 'ingredients' field: main ingredients in English (comma-separated, max 6).\n");
        sb.append("10. 'ingredientsAr' field: same ingredients in Arabic.\n\n");
        sb.append("Reply ONLY with this JSON array, nothing else:\n");
        sb.append("[{\"name\":\"...\",\"nameAr\":\"...\",\"reason\":\"...\",\"matchPercent\":90,\"weightGrams\":200,\"calories\":120.0,\"protein\":3.0,\"carbs\":15.0,\"fat\":5.0,\"ingredients\":\"...\",\"ingredientsAr\":\"...\"},");
        sb.append("{\"name\":\"...\",\"nameAr\":\"...\",\"reason\":\"...\",\"matchPercent\":85,\"weightGrams\":200,\"calories\":120.0,\"protein\":3.0,\"carbs\":15.0,\"fat\":5.0,\"ingredients\":\"...\",\"ingredientsAr\":\"...\"},");
        sb.append("{\"name\":\"...\",\"nameAr\":\"...\",\"reason\":\"...\",\"matchPercent\":80,\"weightGrams\":200,\"calories\":120.0,\"protein\":3.0,\"carbs\":15.0,\"fat\":5.0,\"ingredients\":\"...\",\"ingredientsAr\":\"...\"}]");
        return sb.toString();
    }

    private List<AiRecommendationManager.Recommendation> parseResponse(String responseBody)
            throws Exception {
        JSONObject root = new JSONObject(responseBody);
        String content = root
                .getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
                .trim();

        // Strip markdown code fences if model added them anyway
        if (content.startsWith("```")) {
            content = content.replaceAll("```[a-z]*\\n?", "").replace("```", "").trim();
        }

        JSONArray arr = new JSONArray(content);
        List<AiRecommendationManager.Recommendation> recs = new ArrayList<>();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject obj = arr.getJSONObject(i);
            String name   = obj.optString("name", "");
            String nameAr = sanitize(obj.optString("nameAr", ""));
            String reason = sanitize(obj.optString("reason", ""));
            int match     = obj.optInt("matchPercent", 80);
            if (!name.isEmpty() && !hasGibberish(name) && !hasGibberish(nameAr)) {
                AiRecommendationManager.Recommendation rec =
                        new AiRecommendationManager.Recommendation(name, nameAr, reason, match);
                rec.weightGrams    = obj.optInt("weightGrams", 0);
                rec.calories       = (float) obj.optDouble("calories", 0);
                rec.protein        = (float) obj.optDouble("protein", 0);
                rec.carbs          = (float) obj.optDouble("carbs", 0);
                rec.fat            = (float) obj.optDouble("fat", 0);
                rec.ingredients    = obj.optString("ingredients", "");
                rec.ingredientsAr  = sanitize(obj.optString("ingredientsAr", ""));
                recs.add(rec);
            }
        }
        return recs;
    }

    /**
     * Remove characters outside Arabic, English, numbers, and basic punctuation.
     */
    private String sanitize(String text) {
        if (text == null) return "";
        // Keep: Arabic (0600-06FF), English (A-Za-z), digits, spaces, common punctuation
        return text.replaceAll("[^\\u0600-\\u06FF\\u0020-\\u007EA-Za-z0-9%'\"().,،؛:-]", "").trim();
    }

    /**
     * Detect gibberish — Chinese, Japanese, Korean, or other unexpected scripts.
     */
    private boolean hasGibberish(String text) {
        if (text == null || text.isEmpty()) return false;
        // Count characters outside Arabic + Latin + digits + punctuation + spaces
        int bad = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            boolean ok = (c >= 0x0600 && c <= 0x06FF)  // Arabic
                    || (c >= 0x0020 && c <= 0x007E)      // Basic Latin + ASCII
                    || (c >= 0xFB50 && c <= 0xFDFF)      // Arabic Presentation Forms-A
                    || (c >= 0xFE70 && c <= 0xFEFF)      // Arabic Presentation Forms-B
                    || Character.isWhitespace(c);
            if (!ok) bad++;
        }
        // If more than 10% of characters are gibberish, flag it
        return bad > text.length() * 0.1;
    }
}
