import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

public class ConcurrentClient {

    private static final int TOTAL_REQUESTS = 1000;
    private static final int THREAD_POOL_SIZE = 20;

    private static final HttpClient client =
            HttpClient.newBuilder()
                    .executor(Executors.newFixedThreadPool(THREAD_POOL_SIZE))
                    .connectTimeout(Duration.ofSeconds(5))
                    .build();

    public static CompletableFuture<Boolean> callApi(String symbol) {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:8080/stock/daily?symbol=" + symbol))
                .GET()
                .timeout(Duration.ofSeconds(50))
                .build();

        return client.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    System.out.println(response.body());
                    if (response.statusCode() == 200) {
                        return true;
                    } else {
                        System.out.println("Error HTTP: " + response.statusCode());
                        return false;
                    }
                })
                .exceptionally(ex -> {
                    System.out.println("Excepción: " + ex.getMessage());
                    return false;
                });
    }

    public static void main(String[] args) {

        System.out.println("Iniciando prueba concurrente...");
        long startTime = System.currentTimeMillis();

        AtomicInteger successCount = new AtomicInteger();
        AtomicInteger errorCount = new AtomicInteger();

        List<CompletableFuture<Boolean>> futures =
                IntStream.range(0, TOTAL_REQUESTS)
                        .mapToObj(i -> callApi("GOOGL"))
                        .toList();

        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        futures.forEach(f -> {
            if (f.join()) {
                successCount.incrementAndGet();
            } else {
                errorCount.incrementAndGet();
            }
        });

        long endTime = System.currentTimeMillis();
        long totalTime = endTime - startTime;

        System.out.println("=================================");
        System.out.println("Total requests: " + TOTAL_REQUESTS);
        System.out.println("Exitosas: " + successCount.get());
        System.out.println("Fallidas: " + errorCount.get());
        System.out.println("Tiempo total: " + totalTime + " ms");
        System.out.println("=================================");
    }
}