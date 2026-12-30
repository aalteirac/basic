package com.example.pictures.picture;

import com.example.pictures.upstream.DownloadedImage;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class PictureRepository {

    private final JdbcClient jdbc;

    public PictureRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Saves all pictures or none of them. */
    @Transactional
    public List<Picture> saveAll(Animal animal, List<DownloadedImage> images) {
        return images.stream().map(image -> save(animal, image)).toList();
    }

    public Optional<PictureContent> findLatest(Animal animal) {
        return jdbc.sql("""
                        SELECT id, content_type, image_data FROM pictures
                        WHERE animal = :animal
                        ORDER BY id DESC
                        LIMIT 1""")
                .param("animal", animal.code())
                .query((row, rowNumber) -> new PictureContent(
                        row.getLong("id"), row.getString("content_type"), row.getBytes("image_data")))
                .optional();
    }

    private Picture save(Animal animal, DownloadedImage image) {
        Instant createdAt = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        var generatedId = new GeneratedKeyHolder();
        jdbc.sql("""
                        INSERT INTO pictures (animal, content_type, source_url, image_data, created_at)
                        VALUES (:animal, :contentType, :sourceUrl, :data, :createdAt)""")
                .param("animal", animal.code())
                .param("contentType", image.contentType())
                .param("sourceUrl", image.sourceUrl())
                .param("data", image.data())
                .param("createdAt", createdAt.atOffset(ZoneOffset.UTC))
                .update(generatedId, "id");
        return new Picture(generatedId.getKey().longValue(), animal.code(), image.contentType(),
                image.data().length, image.sourceUrl(), createdAt);
    }
}
