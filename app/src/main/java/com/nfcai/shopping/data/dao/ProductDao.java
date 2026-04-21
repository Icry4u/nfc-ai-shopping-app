package com.nfcai.shopping.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.nfcai.shopping.data.entity.Product;

import java.util.List;

@Dao
public interface ProductDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(Product product);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<Product> products);

    @Query("SELECT * FROM products WHERE nfcTagId = :tagId LIMIT 1")
    LiveData<Product> getProductByTagId(String tagId);

    @Query("SELECT * FROM products WHERE nfcTagId = :tagId LIMIT 1")
    Product getProductByTagIdSync(String tagId);

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    LiveData<Product> getProductById(int id);

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    Product getProductByIdSync(int id);

    @Query("SELECT * FROM products")
    LiveData<List<Product>> getAllProducts();

    @Query("SELECT COUNT(*) FROM products")
    int getProductCount();

    @Query("SELECT * FROM products WHERE name LIKE '%' || :query || '%' OR nameAr LIKE '%' || :query || '%' LIMIT 1")
    Product searchByNameSync(String query);
}
