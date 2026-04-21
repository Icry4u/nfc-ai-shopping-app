package com.nfcai.shopping;

import android.app.Application;

import com.nfcai.shopping.data.database.AppDatabase;

/**
 * Application class for NFC-AI Shopping Assistant.
 * Initializes the Room database on app start.
 */
public class App extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        // Initialize database (triggers seed data on first run)
        AppDatabase.getInstance(this);
    }
}
