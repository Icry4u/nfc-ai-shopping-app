package com.nfcai.shopping.data.repository;

import android.app.Application;

import androidx.lifecycle.LiveData;

import com.nfcai.shopping.data.dao.ProductDao;
import com.nfcai.shopping.data.dao.ScanHistoryDao;
import com.nfcai.shopping.data.database.AppDatabase;
import com.nfcai.shopping.data.entity.Product;
import com.nfcai.shopping.data.entity.ScanHistory;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ShoppingRepository {

    private final ProductDao productDao;
    private final ScanHistoryDao scanHistoryDao;
    private final ExecutorService executor;

    public ShoppingRepository(Application application) {
        AppDatabase db = AppDatabase.getInstance(application);
        productDao = db.productDao();
        scanHistoryDao = db.scanHistoryDao();
        executor = Executors.newSingleThreadExecutor();
    }

    // Product queries
    public LiveData<Product> getProductByTagId(String tagId) {
        return productDao.getProductByTagId(tagId);
    }

    public LiveData<Product> getProductById(int id) {
        return productDao.getProductById(id);
    }

    public LiveData<List<Product>> getAllProducts() {
        return productDao.getAllProducts();
    }

    public void getProductByTagIdSync(String tagId, ProductCallback callback) {
        executor.execute(() -> {
            Product product = productDao.getProductByTagIdSync(tagId);
            callback.onResult(product);
        });
    }

    // Scan history
    public void insertScanHistory(int productId) {
        executor.execute(() -> {
            ScanHistory history = new ScanHistory(productId, System.currentTimeMillis());
            scanHistoryDao.insert(history);
        });
    }

    public LiveData<List<ScanHistory>> getAllHistory() {
        return scanHistoryDao.getAllHistory();
    }

    public LiveData<List<ScanHistory>> getRecentScans() {
        return scanHistoryDao.getRecentScans();
    }

    public LiveData<Integer> getTotalScanCount() {
        return scanHistoryDao.getTotalScanCount();
    }

    public LiveData<Integer> getAllergenAlertCount() {
        return scanHistoryDao.getAllergenAlertCount();
    }

    public Product getProductByIdSync(int id) {
        // WARNING: call only from background thread
        return productDao.getProductByIdSync(id);
    }

    public void clearHistory() {
        executor.execute(scanHistoryDao::deleteAll);
    }

    public void searchProductByName(String query, ProductCallback callback) {
        executor.execute(() -> {
            Product product = productDao.searchByNameSync(query);
            callback.onResult(product);
        });
    }

    // Callback interface for async product lookup
    public interface ProductCallback {
        void onResult(Product product);
    }
}
