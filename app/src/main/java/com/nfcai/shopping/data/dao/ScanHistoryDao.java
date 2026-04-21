package com.nfcai.shopping.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.nfcai.shopping.data.entity.ScanHistory;

import java.util.List;

@Dao
public interface ScanHistoryDao {
    @Insert
    void insert(ScanHistory scanHistory);

    @Query("SELECT * FROM scan_history ORDER BY scannedAt DESC")
    LiveData<List<ScanHistory>> getAllHistory();

    @Query("SELECT * FROM scan_history ORDER BY scannedAt DESC LIMIT 5")
    LiveData<List<ScanHistory>> getRecentScans();

    @Query("SELECT COUNT(*) FROM scan_history")
    LiveData<Integer> getTotalScanCount();

    @Query("SELECT COUNT(*) FROM scan_history")
    int getTotalScanCountSync();

    @Query("SELECT COUNT(DISTINCT sh.id) FROM scan_history sh " +
           "INNER JOIN products p ON sh.productId = p.id " +
           "WHERE p.allergens IS NOT NULL AND p.allergens != ''")
    LiveData<Integer> getAllergenAlertCount();

    @Query("SELECT COUNT(DISTINCT sh.id) FROM scan_history sh " +
           "INNER JOIN products p ON sh.productId = p.id " +
           "WHERE p.allergens IS NOT NULL AND p.allergens != ''")
    int getAllergenAlertCountSync();

    @Query("DELETE FROM scan_history")
    void deleteAll();
}
