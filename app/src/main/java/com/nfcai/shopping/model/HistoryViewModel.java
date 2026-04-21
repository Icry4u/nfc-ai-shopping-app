package com.nfcai.shopping.model;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.nfcai.shopping.data.entity.Product;
import com.nfcai.shopping.data.entity.ScanHistory;
import com.nfcai.shopping.data.repository.ShoppingRepository;

import java.util.List;

/**
 * ViewModel for HistoryFragment.
 * Manages scan history data with filtering support.
 */
public class HistoryViewModel extends AndroidViewModel {

    private final ShoppingRepository repository;
    private final LiveData<List<ScanHistory>> allHistory;

    public HistoryViewModel(@NonNull Application application) {
        super(application);
        repository = new ShoppingRepository(application);
        allHistory = repository.getAllHistory();
    }

    public LiveData<List<ScanHistory>> getAllHistory() {
        return allHistory;
    }

    public LiveData<Product> getProductById(int productId) {
        return repository.getProductById(productId);
    }

    public Product getProductByIdSync(int productId) {
        return repository.getProductByIdSync(productId);
    }

    public void clearHistory() {
        repository.clearHistory();
    }
}
