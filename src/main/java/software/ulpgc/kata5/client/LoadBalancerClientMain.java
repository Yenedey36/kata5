package software.ulpgc.kata5.client;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.TreeMap;

public class LoadBalancerClientMain {
    public static void main(String[] args) throws Exception {
        String baseUrl = args.length > 0 ? args[0] : "http://localhost:8080";
        int requests = args.length > 1 ? Integer.parseInt(args[1]) : 8;

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();

        testEndpoint(client, baseUrl + "/api/v1/books", requests);
        System.out.println();
        testEndpoint(client, baseUrl + "/api/v2/books", requests);
    }

    private static void testEndpoint(HttpClient client, String url, int requests) throws Exception {
        System.out.println("=== Testing " + url + " (" + requests + " requests) ===");
        Map<String, Integer> distribution = new TreeMap<>();

        for (int i = 1; i <= requests; i++) {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(3))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            String node = response.headers().firstValue("X-Node").orElse("unknown");
            String apiVersion = response.headers().firstValue("X-Api-Version").orElse("unknown");

            distribution.merge(node, 1, Integer::sum);
            System.out.printf("  #%02d -> status=%d | X-Node=%-10s | X-Api-Version=%s%n",
                    i, response.statusCode(), node, apiVersion);
        }

        System.out.println("Distribution summary:");
        distribution.forEach((node, count) ->
                System.out.printf("  %-10s : %d requests%n", node, count));
    }
}
