package com.nfcai.shopping.util;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;

import java.util.Locale;

/**
 * Helper to change the app locale at runtime.
 * Supports English and Arabic language switching.
 */
public class LocaleHelper {

    /**
     * Apply the saved language from preferences to the given context.
     * Call this in Activity.attachBaseContext() and Application.attachBaseContext().
     */
    public static Context applyLocale(Context context) {
        PreferencesManager prefs = new PreferencesManager(context);
        String lang = prefs.getLanguage();
        return updateResources(context, lang);
    }

    /**
     * Set a new locale and return the updated context.
     */
    public static Context updateResources(Context context, String language) {
        Locale locale = new Locale(language);
        Locale.setDefault(locale);

        Resources res = context.getResources();
        Configuration config = new Configuration(res.getConfiguration());
        config.setLocale(locale);
        config.setLayoutDirection(locale);

        return context.createConfigurationContext(config);
    }
}
