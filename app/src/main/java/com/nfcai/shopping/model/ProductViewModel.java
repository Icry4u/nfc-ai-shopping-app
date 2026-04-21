package com.nfcai.shopping.model;

import android.app.Application;
import android.content.Context;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.nfcai.shopping.data.entity.Product;
import com.nfcai.shopping.data.repository.ShoppingRepository;
import com.nfcai.shopping.network.AiRecommendationManager;
import com.nfcai.shopping.util.PreferencesManager;

import java.util.List;

/**
 * ViewModel for ProductDetailFragment.
 * Manages product data and AI recommendations.
 */
public class ProductViewModel extends AndroidViewModel {

    private final ShoppingRepository repository;
    private final AiRecommendationManager aiManager;
    private final PreferencesManager preferencesManager;
    private final MutableLiveData<List<AiRecommendationManager.Recommendation>> recommendations = new MutableLiveData<>();
    private final MutableLiveData<String> aiError = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoadingAi = new MutableLiveData<>(false);

    public ProductViewModel(@NonNull Application application) {
        super(application);
        repository = new ShoppingRepository(application);
        aiManager = new AiRecommendationManager();
        preferencesManager = new PreferencesManager(application);
        aiManager.setLanguage(preferencesManager.getLanguage());
    }

    public LiveData<Product> getProductById(int productId) {
        return repository.getProductById(productId);
    }

    /**
     * Fetch AI recommendations for the given product.
     */
    /**
     * Fetch AI recommendations. Pass the Activity context so string resources
     * resolve with the correct locale for the local fallback.
     */
    public void fetchRecommendations(Product product, Context activityContext) {
        if (!preferencesManager.isAiEnabled()) {
            aiError.setValue("AI recommendations are disabled");
            return;
        }

        aiManager.setContext(activityContext);
        isLoadingAi.setValue(true);
        String userProfile = preferencesManager.getDietaryProfile();

        aiManager.getRecommendations(
                product.name,
                product.ingredients,
                product.allergens,
                userProfile,
                product.calories,
                product.fat,
                new AiRecommendationManager.RecommendationCallback() {
                    @Override
                    public void onSuccess(List<AiRecommendationManager.Recommendation> recs) {
                        recommendations.postValue(recs);
                        isLoadingAi.postValue(false);
                    }

                    @Override
                    public void onError(String message) {
                        aiError.postValue(message);
                        isLoadingAi.postValue(false);
                    }
                }
        );
    }

    public LiveData<List<AiRecommendationManager.Recommendation>> getRecommendations() {
        return recommendations;
    }

    public LiveData<String> getAiError() {
        return aiError;
    }

    public LiveData<Boolean> getIsLoadingAi() {
        return isLoadingAi;
    }

    /**
     * Check if product has allergen conflict with user profile.
     */
    public boolean hasAllergenConflict(String allergens) {
        return preferencesManager.hasAllergenConflict(allergens);
    }

    public String getUserDietaryProfile() {
        return preferencesManager.getDietaryProfile();
    }

    public void searchProductByName(String name, ShoppingRepository.ProductCallback callback) {
        repository.searchProductByName(name, callback);
    }
}
