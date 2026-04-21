package com.nfcai.shopping.data.entity;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import com.nfcai.shopping.util.TashkeelHelper;

@Entity(tableName = "products", indices = {@Index(value = "nfcTagId", unique = true)})
public class Product {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public String nfcTagId;

    // English fields
    public String name;
    public String brand;
    public String ingredients;
    public String allergens;  // comma-separated: "dairy,gluten,nuts"

    // Arabic fields
    public String nameAr;
    public String brandAr;
    public String ingredientsAr;
    public String allergensAr;  // Arabic allergen labels: "ألبان,غلوتين"

    // Language-neutral fields
    public int weightGrams;
    public float calories;
    public float protein;
    public float carbs;
    public float fat;
    public boolean isHalal;
    public String imageEmoji;

    // Full constructor
    public Product(String nfcTagId, String name, String brand, int weightGrams,
                   float calories, float protein, float carbs, float fat,
                   String ingredients, String allergens, boolean isHalal, String imageEmoji,
                   String nameAr, String brandAr, String ingredientsAr, String allergensAr) {
        this.nfcTagId = nfcTagId;
        this.name = name;
        this.brand = brand;
        this.weightGrams = weightGrams;
        this.calories = calories;
        this.protein = protein;
        this.carbs = carbs;
        this.fat = fat;
        this.ingredients = ingredients;
        this.allergens = allergens;
        this.isHalal = isHalal;
        this.imageEmoji = imageEmoji;
        this.nameAr = nameAr;
        this.brandAr = brandAr;
        this.ingredientsAr = ingredientsAr;
        this.allergensAr = allergensAr;
    }

    /** Get localized product name for UI display (tashkeel stripped) */
    public String getLocalizedName(String lang) {
        String raw = "ar".equals(lang) && nameAr != null ? nameAr : name;
        return "ar".equals(lang) ? TashkeelHelper.strip(raw) : raw;
    }

    /** Get localized brand name for UI display (tashkeel stripped) */
    public String getLocalizedBrand(String lang) {
        String raw = "ar".equals(lang) && brandAr != null ? brandAr : brand;
        return "ar".equals(lang) ? TashkeelHelper.strip(raw) : raw;
    }

    /** Get localized ingredients for UI display (tashkeel stripped) */
    public String getLocalizedIngredients(String lang) {
        String raw = "ar".equals(lang) && ingredientsAr != null ? ingredientsAr : ingredients;
        return "ar".equals(lang) ? TashkeelHelper.strip(raw) : raw;
    }

    /** Get localized allergen labels for UI display (tashkeel stripped) */
    public String getLocalizedAllergens(String lang) {
        String raw = "ar".equals(lang) && allergensAr != null ? allergensAr : allergens;
        return "ar".equals(lang) ? TashkeelHelper.strip(raw) : raw;
    }

    /** Get localized product name with tashkeel for TTS */
    public String getLocalizedNameTts(String lang) {
        return "ar".equals(lang) && nameAr != null ? nameAr : name;
    }

    /** Get localized brand with tashkeel for TTS */
    public String getLocalizedBrandTts(String lang) {
        return "ar".equals(lang) && brandAr != null ? brandAr : brand;
    }

    /** Get localized ingredients with tashkeel for TTS */
    public String getLocalizedIngredientsTts(String lang) {
        return "ar".equals(lang) && ingredientsAr != null ? ingredientsAr : ingredients;
    }

    /** Get localized allergens with tashkeel for TTS */
    public String getLocalizedAllergensTts(String lang) {
        return "ar".equals(lang) && allergensAr != null ? allergensAr : allergens;
    }
}
