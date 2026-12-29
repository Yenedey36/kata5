package software.ulpgc.kata5.adapters;

import com.google.gson.Gson;
import software.ulpgc.kata5.ports.ServiceRegistry;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

public class ConsulServiceRegistry implements ServiceRegistry {
    private final String consulUrl;
    private final HttpClient httpClient;
    private final Gson gson;

    public ConsulServiceRegistry(String consulUrl) {
        this.consulUrl = consulUrl.endsWith("/") ? consulUrl.substring(0, consulUrl.length() - 1) : consulUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
        this.gson = new Gson();
    }

    @Override
    public void register(String serviceId, String serviceName, String host, int port) {
        Map<String, Object> check = Map.of(
                "HTTP", "http://" + host + ":" + port + "/health",
                "Interval", "2s",
                "Timeout", "1s",
                "DeregisterCriticalServiceAfter", "1m"
        );

        Map<String, Object> payload = Map.of(
                "ID", serviceId,
                "Name", serviceName,
                "Tags", List.of("tcp"),
                "Address", host,
                "Port", port,
                "Check", check
        );

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(consulUrl + "/v1/agent/service/register"))
                .timeout(Duration.ofSeconds(3))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(gson.toJson(payload)))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("Consul registration failed (" + response.statusCode() + "): " + response.body());
            }
        } catch (Exception e) {
            throw new IllegalStateException("Could not register service in Consul at " + consulUrl, e);
        }
    }

    @Override
    public void deregister(String serviceId) {
        String encodedId = URLEncoder.encode(serviceId, StandardCharsets.UTF_8);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(consulUrl + "/v1/agent/service/deregister/" + encodedId))
                .timeout(Duration.ofSeconds(3))
                .PUT(HttpRequest.BodyPublishers.noBody())
                .build();

        try {
            httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (Exception e) {
            System.err.println("Warning: could not deregister " + serviceId + " from Consul: " + e.getMessage());
        }
    }
}
