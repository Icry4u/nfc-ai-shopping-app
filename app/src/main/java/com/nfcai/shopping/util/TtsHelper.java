package com.nfcai.shopping.util;

import android.content.Context;
import android.media.MediaPlayer;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.speech.tts.Voice;
import android.util.Log;

import com.nfcai.shopping.network.EdgeTtsClient;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Locale;
import java.util.Set;

/**
 * Text-to-Speech helper with Edge neural TTS (primary, free)
 * and Android built-in TTS (offline fallback).
 *
 * Arabic: ar-SA-ZariyahNeural (Edge) / device voice (fallback)
 * English: en-US-JennyNeural (Edge) / device voice (fallback)
 *
 * No API key or billing required — uses Microsoft Edge's free neural voices.
 */
public class TtsHelper implements TextToSpeech.OnInitListener {

    private static final String TAG = "TtsHelper";

    private final Context context;
    private final String language;

    // Edge TTS (primary — free neural voices)
    private final EdgeTtsClient edgeTts;
    private MediaPlayer mediaPlayer;

    // Fallback Android TTS (offline)
    private TextToSpeech fallbackTts;
    private boolean fallbackReady = false;

    // Pending speech (if called before fallback is initialized)
    private String pendingSpeech = null;
    private Runnable pendingOnDone = null;

    private PreferencesManager prefsManager;

    public TtsHelper(Context context, String language) {
        this.context = context.getApplicationContext();
        this.language = language;
        this.edgeTts = new EdgeTtsClient();
        this.prefsManager = new PreferencesManager(this.context);

        // Always initialize fallback Android TTS in parallel
        fallbackTts = new TextToSpeech(this.context, this);
    }

    public TtsHelper(Context context) {
        this(context, "en");
    }

    // --- Fallback Android TTS initialization ---

    @Override
    public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS) {
            Locale locale = "ar".equals(language) ? new Locale("ar") : Locale.US;
            int result = fallbackTts.setLanguage(locale);
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                fallbackTts.setLanguage(Locale.US);
                locale = Locale.US;
            }
            selectBestVoice(locale);
            fallbackTts.setSpeechRate(prefsManager != null ? prefsManager.getAndroidTtsRate() : 1.15f);
            fallbackTts.setPitch(1.0f);
            fallbackReady = true;
            Log.d(TAG, "Fallback TTS ready (language: " + language + ")");

            // If speech was queued before init — capture and clear atomically
            String queuedSpeech = pendingSpeech;
            Runnable queuedOnDone = pendingOnDone;
            pendingSpeech = null;
            pendingOnDone = null;
            if (queuedSpeech != null) {
                if (queuedOnDone != null) {
                    speakThenRun(queuedSpeech, queuedOnDone);
                } else {
                    speak(queuedSpeech);
                }
            }
        } else {
            Log.e(TAG, "Fallback TTS initialization failed");
        }
    }

    private void selectBestVoice(Locale locale) {
        try {
            Set<Voice> voices = fallbackTts.getVoices();
            if (voices == null || voices.isEmpty()) return;

            String langTag = locale.getLanguage();
            Voice bestVoice = null;
            int bestScore = -1;

            for (Voice voice : voices) {
                if (voice.isNetworkConnectionRequired()) continue;
                if (!voice.getLocale().getLanguage().equals(langTag)) continue;

                int score = 500 - voice.getQuality();
                String name = voice.getName().toLowerCase();
                if (name.contains("enhanced") || name.contains("neural") || name.contains("premium")) {
                    score += 200;
                }
                if (name.contains("female") || name.contains("woman")) {
                    score += 50;
                }
                if (score > bestScore) {
                    bestScore = score;
                    bestVoice = voice;
                }
            }

            if (bestVoice != null) {
                fallbackTts.setVoice(bestVoice);
                Log.d(TAG, "Fallback voice: " + bestVoice.getName());
            }
        } catch (Exception e) {
            Log.w(TAG, "Voice selection failed: " + e.getMessage());
        }
    }

    // --- Public API ---

    private volatile boolean speaking = false;
    private volatile int speakGeneration = 0;

    /** Returns true if TTS is currently speaking. */
    public boolean isSpeaking() {
        return speaking;
    }

    /**
     * Speak text using Edge neural TTS (primary) or Android TTS (fallback).
     */
    public void speak(String text) {
        if (text == null || text.isEmpty()) return;
        stopAll();
        speaking = true;
        final int gen = ++speakGeneration;

        Runnable markDone = () -> { if (gen == speakGeneration) speaking = false; };
        if (isNetworkAvailable()) {
            edgeSpeak(text, markDone);
        } else {
            fallbackSpeakThenRun(text, markDone);
        }
    }

    /**
     * Speak text, then run callback when finished.
     */
    public void speakThenRun(String text, Runnable onDone) {
        if (text == null || text.isEmpty()) {
            if (onDone != null) onDone.run();
            return;
        }
        stopAll();
        speaking = true;
        final int gen = ++speakGeneration;

        Runnable wrappedDone = () -> {
            if (gen != speakGeneration) return; // stale — a newer speak took over
            speaking = false;
            if (onDone != null) onDone.run();
        };
        if (isNetworkAvailable()) {
            edgeSpeak(text, wrappedDone);
        } else {
            fallbackSpeakThenRun(text, wrappedDone);
        }
    }

    public void stop() {
        speaking = false;
        stopAll();
    }

    public boolean isReady() {
        return true; // Edge TTS needs no init; fallback inits in background
    }

    public void shutdown() {
        stopAll();
        if (edgeTts != null) {
            edgeTts.cancel();
        }
        if (fallbackTts != null) {
            fallbackTts.setOnUtteranceProgressListener(null);
            fallbackTts.stop();
            fallbackTts.shutdown();
            fallbackTts = null;
            fallbackReady = false;
        }
        pendingSpeech = null;
        pendingOnDone = null;
    }

    // --- Edge TTS (primary) ---

    private void edgeSpeak(String text, Runnable onDone) {
        final int gen = speakGeneration;
        String voice = "ar".equals(language)
                ? EdgeTtsClient.VOICE_AR_FEMALE
                : EdgeTtsClient.VOICE_EN_FEMALE;

        String rate = prefsManager != null ? prefsManager.getEdgeTtsRate() : "+15%";
        edgeTts.synthesize(text, voice, rate, new EdgeTtsClient.TtsCallback() {
            @Override
            public void onAudioReady(byte[] mp3Bytes) {
                if (gen != speakGeneration) return; // stale — discard
                playMp3Bytes(mp3Bytes, onDone);
            }

            @Override
            public void onError(String error) {
                if (gen != speakGeneration) return; // stale — discard
                Log.w(TAG, "Edge TTS failed, using fallback: " + error);
                android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
                handler.post(() -> {
                    if (gen != speakGeneration) return;
                    if (onDone != null) {
                        fallbackSpeakThenRun(text, onDone);
                    } else {
                        fallbackSpeak(text);
                    }
                });
            }
        });
    }

    private void playMp3Bytes(byte[] mp3Bytes, Runnable onDone) {
        try {
            File tempFile = File.createTempFile("edge_tts_", ".mp3", context.getCacheDir());

            try (FileOutputStream fos = new FileOutputStream(tempFile)) {
                fos.write(mp3Bytes);
            }

            // Must run MediaPlayer on main thread
            android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
            handler.post(() -> {
                try {
                    releaseMediaPlayer();
                    mediaPlayer = new MediaPlayer();
                    mediaPlayer.setDataSource(tempFile.getAbsolutePath());
                    mediaPlayer.setOnCompletionListener(mp -> {
                        releaseMediaPlayer();
                        tempFile.delete();
                        if (onDone != null) onDone.run();
                    });
                    mediaPlayer.setOnErrorListener((mp, what, extra) -> {
                        Log.e(TAG, "MediaPlayer error: " + what);
                        releaseMediaPlayer();
                        tempFile.delete();
                        if (onDone != null) onDone.run();
                        return true;
                    });
                    mediaPlayer.prepare();
                    mediaPlayer.start();
                    Log.d(TAG, "Playing Edge neural audio (" + mp3Bytes.length + " bytes)");
                } catch (IOException e) {
                    Log.e(TAG, "MediaPlayer setup failed: " + e.getMessage());
                    tempFile.delete();
                    if (onDone != null) onDone.run();
                }
            });
        } catch (IOException e) {
            Log.e(TAG, "Failed to write temp audio: " + e.getMessage());
            if (onDone != null) onDone.run();
        }
    }

    // --- Fallback Android TTS (offline) ---

    private void applyTtsSpeed() {
        if (prefsManager != null) {
            fallbackTts.setSpeechRate(prefsManager.getAndroidTtsRate());
        }
    }

    private void fallbackSpeak(String text) {
        if (!fallbackReady) {
            pendingSpeech = text;
            pendingOnDone = null;
            return;
        }
        applyTtsSpeed();
        fallbackTts.setOnUtteranceProgressListener(null);
        fallbackTts.stop();
        fallbackTts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tts_utterance");
    }

    private void fallbackSpeakThenRun(String text, Runnable onDone) {
        if (!fallbackReady) {
            pendingSpeech = text;
            pendingOnDone = onDone;
            return;
        }
        applyTtsSpeed();
        final String utteranceId = "tts_chain_" + System.currentTimeMillis();
        fallbackTts.setOnUtteranceProgressListener(null);
        fallbackTts.stop();
        fallbackTts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override public void onStart(String id) {}
            @Override public void onError(String id) {
                if (id.equals(utteranceId)) {
                    fallbackTts.setOnUtteranceProgressListener(null);
                    if (onDone != null) onDone.run();
                }
            }
            @Override
            public void onDone(String id) {
                if (id.equals(utteranceId)) {
                    fallbackTts.setOnUtteranceProgressListener(null);
                    if (onDone != null) onDone.run();
                }
            }
        });
        fallbackTts.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId);
    }

    // --- Utilities ---

    private void stopAll() {
        if (edgeTts != null) {
            edgeTts.cancel();
        }
        releaseMediaPlayer();
        if (fallbackTts != null) {
            fallbackTts.setOnUtteranceProgressListener(null);
            fallbackTts.stop();
        }
    }

    private void releaseMediaPlayer() {
        if (mediaPlayer != null) {
            try {
                if (mediaPlayer.isPlaying()) {
                    mediaPlayer.stop();
                }
                mediaPlayer.release();
            } catch (Exception e) {
                // ignore
            }
            mediaPlayer = null;
        }
    }

    private boolean isNetworkAvailable() {
        try {
            ConnectivityManager cm = (ConnectivityManager)
                    context.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
            return activeNetwork != null && activeNetwork.isConnected();
        } catch (Exception e) {
            return false;
        }
    }
}
