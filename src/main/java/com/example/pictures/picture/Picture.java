package com.example.pictures.picture;

import java.time.Instant;

/** Details of a stored picture, without the image bytes. */
public record Picture(long id, String animal, String contentType, int sizeBytes, String sourceUrl, Instant createdAt) {
}
