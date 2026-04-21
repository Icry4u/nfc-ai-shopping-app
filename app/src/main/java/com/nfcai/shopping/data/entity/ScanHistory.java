package com.nfcai.shopping.data.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "scan_history",
        foreignKeys = @ForeignKey(
                entity = Product.class,
                parentColumns = "id",
                childColumns = "productId",
                onDelete = ForeignKey.CASCADE),
        indices = {@Index("productId")})
public class ScanHistory {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public int productId;
    public long scannedAt;

    public ScanHistory(int productId, long scannedAt) {
        this.productId = productId;
        this.scannedAt = scannedAt;
    }
}
