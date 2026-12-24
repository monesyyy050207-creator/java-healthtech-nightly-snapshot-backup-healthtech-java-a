package com.example.healthtech;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class InfraiStorageClient {
    private static final String BASE = "https://api.infrai.cc";
    private final String key;
    private final HttpClient http;

    public InfraiStorageClient(String key) {
        this.key = key;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    public void createBucket(String name) throws IOException, InterruptedException {
        call("POST", "/v1/storage/bucket/create", "{\"name\":\"" + escape(name) + "\"}");
    }

    public void putSnapshot(String bucket, String objectKey, String snapshot, String idempotencyKey)
            throws IOException, InterruptedException {
        // canonical capability: storage.object.presign
        String body = "{\"op\":\"put\",\"expires_seconds\":600,\"content_type\":\"application/json\",\"idempotency_key\":\""
                + escape(idempotencyKey) + "\"}";
        String envelope = call("POST", "/v1/storage/object/presign/" + bucket + "/" + objectKey, body);
        Matcher matcher = Pattern.compile("\\\"url\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"").matcher(envelope);
        if (!matcher.find()) throw new IOException("presign response did not include a URL");
        HttpRequest request = HttpRequest.newBuilder(URI.create(matcher.group(1)))
                .timeout(Duration.ofSeconds(30)).header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(snapshot, StandardCharsets.UTF_8)).build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() >= 400) throw new IOException("object upload failed: " + response.statusCode());
    }

    private String call(String method, String path, String body) throws IOException, InterruptedException {
        int attempt = 0;
        while (true) {
            HttpRequest request = HttpRequest.newBuilder(URI.create(BASE + path)).timeout(Duration.ofSeconds(30))
                    .header("Authorization", "Bearer " + key).header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(body)).build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            String envelope = response.body();
            if (!envelope.contains("\"ok\":true")) throw new IOException("Infrai request rejected: " + envelope);
            if (response.statusCode() == 429 && attempt < 3) {
                long delay = retryDelay(response, attempt++);
                Thread.sleep(delay);
                continue;
            }
            if (response.statusCode() >= 500) throw new IOException("Infrai request failed: " + response.statusCode());
            return envelope;
        }
    }

    private long retryDelay(HttpResponse<String> response, int attempt) {
        return response.headers().firstValue("Retry-After").map(v -> Long.parseLong(v) * 1000)
                .orElse(250L * (1L << attempt));
    }

    private String escape(String value) { return value.replace("\\", "\\\\").replace("\"", "\\\""); }
}
