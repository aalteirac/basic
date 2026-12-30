package com.example.pictures.upstream;

import com.example.pictures.config.PictureProperties;
import com.example.pictures.picture.Animal;
import io.micrometer.core.instrument.MeterRegistry;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Downloads one random picture from the site configured for an animal. */
@Component
public class ImageClient {

    private static final Logger log = LoggerFactory.getLogger(ImageClient.class);

    private final PictureProperties properties;
    private final MeterRegistry meters;
    private final RestClient restClient;

    public ImageClient(PictureProperties properties, MeterRegistry meters) {
        this.properties = properties;
        this.meters = meters;
        var httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.timeout())
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        var requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.timeout());
        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
    }

    public DownloadedImage fetch(Animal animal) {
        String url = randomUrl(animal);
        long start = System.nanoTime();
        String outcome = "failure";
        try {
            DownloadedImage image = download(url);
            outcome = "success";
            return image;
        } finally {
            Duration duration = Duration.ofNanos(System.nanoTime() - start);
            meters.timer("pictures.upstream.fetch", "animal", animal.code(), "outcome", outcome).record(duration);
            log.info("upstream fetch animal={} url={} outcome={} durationMs={}",
                    animal.code(), url, outcome, duration.toMillis());
        }
    }

    // Some sites return the same picture for the same size, so a random size gives a random picture.
    private String randomUrl(Animal animal) {
        var random = ThreadLocalRandom.current();
        return properties.sources().get(animal)
                .replace("{width}", String.valueOf(random.nextInt(200, 601)))
                .replace("{height}", String.valueOf(random.nextInt(200, 601)));
    }

    private DownloadedImage download(String url) {
        try {
            return restClient.get().uri(url).exchange((request, response) -> {
                if (!response.getStatusCode().is2xxSuccessful()) {
                    throw new UpstreamException(url + " answered HTTP " + response.getStatusCode().value());
                }
                // Read one byte past the limit to detect oversized images without loading them fully.
                byte[] data = response.getBody().readNBytes(properties.maxImageBytes() + 1);
                if (data.length > properties.maxImageBytes()) {
                    throw new UpstreamException(url + " returned more than " + properties.maxImageBytes() + " bytes");
                }
                String contentType = ImageType.detect(data)
                        .orElseThrow(() -> new UpstreamException(url + " did not return an image"));
                return new DownloadedImage(data, contentType, url);
            });
        } catch (RestClientException e) {
            throw new UpstreamException("Could not reach " + url + " (" + e.getMostSpecificCause() + ")", e);
        }
    }
}
