package dev.orwell;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** Копит события и шлёт пачками; одинаковые склеивает, чтобы Discord не резал по лимиту. */
final class Webhook {
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private static final Map<String, Integer> queue = new LinkedHashMap<>();
    private static ScheduledExecutorService worker;
    private static String url = "";
    private static int dropped;

    static String clean(String s) {
        s = s.replace('`', '\'').replace('\n', ' ');
        return "`" + (s.length() > 300 ? s.substring(0, 300) + "…" : s) + "`";
    }

    static synchronized void add(String line) {
        System.out.println("[Orwell] " + line);
        if (queue.size() < 500 || queue.containsKey(line)) queue.merge(line, 1, Integer::sum);
        else dropped++;
    }

    static void start(String webhook) {
        url = webhook;
        if (url.isEmpty()) System.err.println("[Orwell] webhook не задан в config/orwell.properties");
        worker = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "orwell-webhook");
            t.setDaemon(true);
            return t;
        });
        worker.scheduleWithFixedDelay(Webhook::flush, 1, 3, TimeUnit.SECONDS);
    }

    static void stop() {
        if (worker == null) return;
        worker.execute(Webhook::flush);
        worker.shutdown();
        try {
            worker.awaitTermination(8, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void flush() {
        if (url.isEmpty()) return;
        var sent = new ArrayList<Map.Entry<String, Integer>>();
        var text = new StringBuilder();
        synchronized (Webhook.class) {
            if (dropped > 0 && queue.size() < 500) {
                queue.put("⚠️ Пропущено событий из-за переполнения: " + dropped, 1);
                dropped = 0;
            }
            for (var e : queue.entrySet()) {
                String line = e.getKey() + (e.getValue() > 1 ? " ×" + e.getValue() : "") + "\n";
                if (text.length() + line.length() > 1900) break;
                text.append(line);
                sent.add(Map.entry(e.getKey(), e.getValue()));
            }
        }
        if (sent.isEmpty()) return;
        var body = new JsonObject();
        body.addProperty("content", text.toString());
        var mentions = new JsonObject();
        mentions.add("parse", new JsonArray()); // никаких @everyone из ников и команд
        body.add("allowed_mentions", mentions);
        try {
            var request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString())).build();
            int code = HTTP.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
            if (code / 100 != 2) {
                System.err.println("[Orwell] Discord ответил " + code);
                return; // повторим на следующем проходе
            }
            synchronized (Webhook.class) {
                for (var e : sent) {
                    queue.computeIfPresent(e.getKey(), (k, n) -> n > e.getValue() ? n - e.getValue() : null);
                }
            }
        } catch (Exception e) {
            System.err.println("[Orwell] не удалось отправить: " + e.getClass().getSimpleName());
        }
    }
}
