package hr.lendit.support;

import com.jayway.jsonpath.JsonPath;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/** A tiny HTTP client for tests: calls the application under test and prepares test data. */
public class TestApi {

    private final String baseUrl;
    private final HttpClient http = HttpClient.newHttpClient();

    public TestApi(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public HttpResponse<String> get(String path) throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(URI.create(baseUrl + path)).GET().build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    public HttpResponse<String> post(String path, String json) throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    /** Creates an item and returns its id. */
    public long createItem(String name) throws IOException, InterruptedException {
        var response = post("/items", "{\"name\":\"" + name + "\"}");
        if (response.statusCode() != 201) {
            throw new IllegalStateException("Could not create item: " + response.statusCode() + " " + response.body());
        }
        return ((Number) JsonPath.read(response.body(), "$.id")).longValue();
    }

    public static String lendJson(long itemId, String borrower) {
        return "{\"itemId\":" + itemId + ",\"borrower\":\"" + borrower + "\"}";
    }

    public static boolean isAvailable(String itemJson) {
        return JsonPath.read(itemJson, "$.available");
    }
}
