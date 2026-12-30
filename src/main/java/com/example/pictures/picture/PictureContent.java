package com.example.pictures.picture;

/** The image bytes of a stored picture. */
public record PictureContent(long id, String contentType, byte[] data) {
}
