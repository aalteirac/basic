package com.example.pictures;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Starts the whole app against an encrypted throw-away database and a stub image site. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PictureApiTest {

    private static final StubImageSite imageSite = new StubImageSite();

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcClient jdbc;

    private final HttpClient http = HttpClient.newHttpClient();

    @DynamicPropertySource
    static void testSettings(DynamicPropertyRegistry registry) {
        registry.add("pictures.database.url", () -> "jdbc:h2:file:./target/test-data/" + UUID.randomUUID() + "/db");
        registry.add("pictures.database.password", () -> UUID.randomUUID().toString());
        registry.add("pictures.database.file-password", () -> UUID.randomUUID().toString());
        for (String animal : new String[] {"cat", "dog", "bear"}) {
            registry.add("pictures.upstream.sources." + animal, () -> imageSite.url() + "/{width}/{height}");
        }
        registry.add("pictures.upstream.max-image-bytes", () -> 100);
    }

    @BeforeEach
    void cleanUp() {
        jdbc.sql("DELETE FROM pictures").update();
        imageSite.reset();
    }

    @ParameterizedTest
    @ValueSource(strings = {"cat", "dog", "bear"})
    void savesTheRequestedNumberOfPictures(String animal) throws Exception {
        HttpResponse<String> response = fetch(animal, 3);

        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(response.body()).contains("\"animal\":\"" + animal + "\"", "\"contentType\":\"image/jpeg\"");
        assertThat(storedPictures()).isEqualTo(3);
    }

    @Test
    void returnsTheMostRecentlySavedPicture() throws Exception {
        imageSite.respondWith(200, StubImageSite.jpeg(1));
        fetch("dog", 1);
        imageSite.respondWith(200, StubImageSite.jpeg(2));
        fetch("dog", 1);
        imageSite.respondWith(200, StubImageSite.jpeg(3));
        fetch("cat", 1);

        HttpResponse<byte[]> latest = get("/api/pictures/dog/latest", BodyHandlers.ofByteArray());

        assertThat(latest.statusCode()).isEqualTo(200);
        assertThat(latest.headers().firstValue("Content-Type")).hasValue("image/jpeg");
        assertThat(latest.body()).isEqualTo(StubImageSite.jpeg(2));
    }

    @Test
    void saysNotFoundWhenNothingIsStored() throws Exception {
        HttpResponse<String> response = get("/api/pictures/bear/latest", BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(response.body()).contains("No bear picture is stored yet", "requestId");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            {"animal":"fox","count":1}  | Unknown animal 'fox'
            {"animal":"dog","count":0}  | count must be at least 1
            {"animal":"dog","count":11} | count must be at most 10
            {"animal":"dog"}            | count is required
            {"count":1}                 | animal is required
            not json                    | The body must be JSON
            """)
    void rejectsBadRequests(String body, String expectedMessage) throws Exception {
        HttpResponse<String> response = post(body);

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.body()).contains(expectedMessage, "requestId");
        assertThat(storedPictures()).isZero();
    }

    @Test
    void rejectsAnUnknownAnimalInTheUrl() throws Exception {
        assertThat(get("/api/pictures/fox/latest", BodyHandlers.ofString()).statusCode()).isEqualTo(400);
    }

    @Test
    void savesNothingWhenOneDownloadFails() throws Exception {
        imageSite.failAfter(2);

        HttpResponse<String> response = fetch("cat", 3);

        assertThat(response.statusCode()).isEqualTo(502);
        assertThat(response.body()).contains("Nothing was saved", "answered HTTP 503");
        assertThat(storedPictures()).isZero();
    }

    @Test
    void rejectsAResponseThatIsNotAnImage() throws Exception {
        imageSite.respondWith(200, "<html>oops</html>".getBytes(StandardCharsets.UTF_8));

        HttpResponse<String> response = fetch("cat", 1);

        assertThat(response.statusCode()).isEqualTo(502);
        assertThat(response.body()).contains("did not return an image");
    }

    @Test
    void rejectsAnImageThatIsTooLarge() throws Exception {
        imageSite.respondWith(200, new byte[101]);

        HttpResponse<String> response = fetch("cat", 1);

        assertThat(response.statusCode()).isEqualTo(502);
        assertThat(response.body()).contains("more than 100 bytes");
    }

    @Test
    void reportsHealthMetricsAndRequestIds() throws Exception {
        fetch("dog", 1);

        assertThat(get("/actuator/health", BodyHandlers.ofString()).body()).contains("\"status\":\"UP\"");
        assertThat(get("/actuator/metrics/pictures.upstream.fetch", BodyHandlers.ofString()).body())
                .contains("COUNT", "outcome");
        assertThat(get("/", BodyHandlers.ofString()).headers().firstValue("X-Request-Id")).isPresent();
    }

    @Test
    void servesTheWebPage() throws Exception {
        assertThat(get("/", BodyHandlers.ofString()).body()).contains("Animal pictures", "app.js");
    }

    private int storedPictures() {
        return jdbc.sql("SELECT COUNT(*) FROM pictures").query(Integer.class).single();
    }

    private HttpResponse<String> fetch(String animal, int count) throws IOException, InterruptedException {
        return post("{\"animal\":\"" + animal + "\",\"count\":" + count + "}");
    }

    private HttpResponse<String> post(String body) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(uri("/api/pictures"))
                .header("Content-Type", "application/json")
                .POST(BodyPublishers.ofString(body))
                .build();
        return http.send(request, BodyHandlers.ofString());
    }

    private <T> HttpResponse<T> get(String path, HttpResponse.BodyHandler<T> handler)
            throws IOException, InterruptedException {
        return http.send(HttpRequest.newBuilder(uri(path)).build(), handler);
    }

    private URI uri(String path) {
        return URI.create("http://127.0.0.1:" + port + path);
    }
}
