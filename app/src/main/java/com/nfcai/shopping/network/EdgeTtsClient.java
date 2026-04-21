package com.nfcai.shopping.network;

import android.util.Log;

import androidx.annotation.NonNull;

import java.io.ByteArrayOutputStream;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;
import okio.ByteString;

/**
 * Edge TTS client — uses Microsoft Edge's free neural TTS via WebSocket.
 * No API key or billing required. Supports 400+ voices including Arabic dialects.
 */
public class EdgeTtsClient {

    private static final String TAG = "EdgeTtsClient";

    private static final String TRUSTED_CLIENT_TOKEN = "6A5AA1D4EAFF4E9FB37E23D68491D6F4";
    private static final String SEC_MS_GEC_VERSION = "1-143.0.3650.75";
    private static final String BASE_WSS_URL =
            "wss://speech.platform.bing.com/consumer/speech/synthesize/readaloud/edge/v1";
    private static final String OUTPUT_FORMAT = "audio-24khz-48kbitrate-mono-mp3";
    private static final long WINDOWS_EPOCH_OFFSET = 11644473600L;
    private static final long TICKS_PER_SECOND = 10_000_000L;

    // Arabic voices (Saudi dialect)
    public static final String VOICE_AR_FEMALE = "ar-SA-ZariyahNeural";
    public static final String VOICE_AR_MALE = "ar-SA-HamedNeural";
    // English voices
    public static final String VOICE_EN_FEMALE = "en-US-JennyNeural";
    public static final String VOICE_EN_MALE = "en-US-GuyNeural";

    private final OkHttpClient httpClient;
    private WebSocket webSocket;

    public interface TtsCallback {
        void onAudioReady(byte[] mp3Bytes);
        void onError(String error);
    }

    public EdgeTtsClient() {
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(5, TimeUnit.SECONDS)
                .writeTimeout(5, TimeUnit.SECONDS)
                .build();
    }

    /**
     * Synthesize text to MP3 audio bytes using Edge neural TTS.
     */
    public void synthesize(String text, String voiceName, String rate, TtsCallback callback) {
        String connectionId = uuid();
        String requestId = uuid();
        String secMsGec = generateSecMsGec();
        String muid = generateMuid();

        String url = BASE_WSS_URL
                + "?TrustedClientToken=" + TRUSTED_CLIENT_TOKEN
                + "&Sec-MS-GEC=" + secMsGec
                + "&Sec-MS-GEC-Version=" + SEC_MS_GEC_VERSION
                + "&ConnectionId=" + connectionId;

        Request request = new Request.Builder()
                .url(url)
                .header("User-Agent",
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
                                + "(KHTML, like Gecko) Chrome/143.0.0.0 Safari/537.36 Edg/143.0.0.0")
                .header("Origin", "chrome-extension://jdiccldimpdaibmpdmddc0ljjieicip")
                .header("Cookie", "MUID=" + muid)
                .build();

        ByteArrayOutputStream audioBuffer = new ByteArrayOutputStream();

        webSocket = httpClient.newWebSocket(request, new WebSocketListener() {
            private boolean finished = false;

            @Override
            public void onOpen(@NonNull WebSocket ws, @NonNull Response response) {
                Log.d(TAG, "WebSocket connected (HTTP " + response.code() + ")");

                // 1. Send speech config
                String configMsg = "X-Timestamp:" + getTimestamp() + "\r\n"
                        + "Content-Type:application/json; charset=utf-8\r\n"
                        + "Path:speech.config\r\n\r\n"
                        + "{\"context\":{\"synthesis\":{\"audio\":{"
                        + "\"metadataoptions\":{\"sentenceBoundaryEnabled\":\"false\","
                        + "\"wordBoundaryEnabled\":\"false\"},"
                        + "\"outputFormat\":\"" + OUTPUT_FORMAT + "\"}}}}";
                ws.send(configMsg);

                // 2. Send SSML
                String langCode = voiceName.substring(0, 5);
                String ssmlMsg = "X-RequestId:" + requestId + "\r\n"
                        + "Content-Type:application/ssml+xml\r\n"
                        + "X-Timestamp:" + getTimestamp() + "Z\r\n"
                        + "Path:ssml\r\n\r\n"
                        + "<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' "
                        + "xml:lang='" + langCode + "'>"
                        + "<voice name='" + voiceName + "'>"
                        + "<prosody pitch='+0Hz' rate='" + rate + "' volume='+0%'>"
                        + escapeXml(text)
                        + "</prosody></voice></speak>";
                ws.send(ssmlMsg);
                Log.d(TAG, "SSML sent for voice: " + voiceName);
            }

            @Override
            public void onMessage(@NonNull WebSocket ws, @NonNull String text) {
                if (text.contains("Path:turn.end") && !finished) {
                    finished = true;
                    Log.d(TAG, "turn.end received, audio size: " + audioBuffer.size());
                    ws.close(1000, "done");
                    if (audioBuffer.size() > 0) {
                        callback.onAudioReady(audioBuffer.toByteArray());
                    } else {
                        callback.onError("No audio data received");
                    }
                }
            }

            @Override
            public void onMessage(@NonNull WebSocket ws, @NonNull ByteString bytes) {
                try {
                    byte[] data = bytes.toByteArray();
                    if (data.length < 2) return;

                    // 2-byte header length (big-endian) + header text + audio data
                    int headerLen = ((data[0] & 0xFF) << 8) | (data[1] & 0xFF);
                    int audioStart = 2 + headerLen;
                    if (audioStart < data.length) {
                        audioBuffer.write(data, audioStart, data.length - audioStart);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error parsing audio chunk: " + e.getMessage());
                }
            }

            @Override
            public void onFailure(@NonNull WebSocket ws, @NonNull Throwable t, Response response) {
                if (!finished) {
                    finished = true;
                    String code = response != null ? " (HTTP " + response.code() + ")" : "";
                    Log.e(TAG, "WebSocket failed" + code + ": " + t.getMessage());
                    callback.onError(t.getMessage());
                }
            }

            @Override
            public void onClosed(@NonNull WebSocket ws, int code, @NonNull String reason) {
                Log.d(TAG, "WebSocket closed: " + code + " " + reason);
            }
        });
    }

    public void cancel() {
        if (webSocket != null) {
            try { webSocket.cancel(); } catch (Exception ignored) {}
            webSocket = null;
        }
    }

    // --- DRM token generation (required since edge-tts v7+) ---

    /**
     * Generate Sec-MS-GEC token: SHA256 of (rounded_ticks + TRUSTED_CLIENT_TOKEN).
     * Ticks = Windows file time (100-ns intervals since 1601-01-01), rounded to 5-min.
     */
    private String generateSecMsGec() {
        try {
            long unixSeconds = System.currentTimeMillis() / 1000;
            long windowsSeconds = unixSeconds + WINDOWS_EPOCH_OFFSET;
            long ticks = windowsSeconds * TICKS_PER_SECOND;
            // Round down to nearest 5-minute interval
            long fiveMinTicks = 5L * 60L * TICKS_PER_SECOND;
            long roundedTicks = ticks - (ticks % fiveMinTicks);

            String input = roundedTicks + TRUSTED_CLIENT_TOKEN;
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes("UTF-8"));

            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02X", b));
            }
            return hex.toString();
        } catch (Exception e) {
            Log.e(TAG, "Failed to generate Sec-MS-GEC: " + e.getMessage());
            return "";
        }
    }

    private String generateMuid() {
        Random random = new Random();
        StringBuilder sb = new StringBuilder(32);
        for (int i = 0; i < 32; i++) {
            sb.append(Integer.toHexString(random.nextInt(16)));
        }
        return sb.toString().toUpperCase(Locale.US);
    }

    private String uuid() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    private String getTimestamp() {
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat(
                "EEE MMM dd yyyy HH:mm:ss 'GMT'Z", Locale.US);
        sdf.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
        return sdf.format(new java.util.Date());
    }

    private String escapeXml(String text) {
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
