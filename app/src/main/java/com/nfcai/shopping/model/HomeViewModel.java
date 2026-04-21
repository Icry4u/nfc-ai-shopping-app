package com.nfcai.shopping.model;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.nfcai.shopping.data.entity.Product;
import com.nfcai.shopping.data.entity.ScanHistory;
import com.nfcai.shopping.data.repository.ShoppingRepository;

import java.util.List;

/**
 * ViewModel for HomeFragment.
 * Manages NFC scan results and recent scan history.
 */
public class HomeViewModel extends AndroidViewModel {

    private final ShoppingRepository repository;
    private final LiveData<List<ScanHistory>> recentScans;
    private final MutableLiveData<Product> scannedProduct = new MutableLiveData<>();
    private final MutableLiveData<String> scanError = new MutableLiveData<>();
    private final MutableLiveData<Boolean> searchNotFound = new MutableLiveData<>();

    public HomeViewModel(@NonNull Application application) {
        super(application);
        repository = new ShoppingRepository(application);
        recentScans = repository.getRecentScans();
    }

    /**
     * Look up a product by NFC tag ID (hex string).
     * Called when NFC tag is detected.
     */
    public void lookupProductByTagId(String tagId) {
        repository.getProductByTagIdSync(tagId, product -> {
            if (product != null) {
                scannedProduct.postValue(product);
                // Record scan in history
                repository.insertScanHistory(product.id);
            } else {
                scanError.postValue(tagId);
            }
        });
    }

    public LiveData<List<ScanHistory>> getRecentScans() {
        return recentScans;
    }

    public LiveData<Product> getScannedProduct() {
        return scannedProduct;
    }

    public LiveData<String> getScanError() {
        return scanError;
    }

    /**
     * Get product by ID (LiveData for observers).
     */
    public LiveData<Product> getProductById(int productId) {
        return repository.getProductById(productId);
    }

    /**
     * Get product by ID synchronously (call from background thread only).
     */
    public Product getProductByIdSync(int productId) {
        return repository.getProductByIdSync(productId);
    }

    /**
     * Search for a product by name.
     * Uses LIKE search on name and nameAr columns.
     */
    public void searchProductByName(String query) {
        repository.searchProductByName(query, product -> {
            if (product != null) {
                scannedProduct.postValue(product);
            } else {
                searchNotFound.postValue(true);
            }
        });
    }

    public LiveData<Boolean> getSearchNotFound() {
        return searchNotFound;
    }

    public void clearSearchNotFound() {
        searchNotFound.setValue(null);
    }

    /**
     * Clear the scanned product after navigation.
     */
    public void clearScannedProduct() {
        scannedProduct.setValue(null);
    }

    public void clearScanError() {
        scanError.setValue(null);
    }
}
