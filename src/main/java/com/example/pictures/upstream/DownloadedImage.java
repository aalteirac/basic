package com.example.pictures.upstream;

public record DownloadedImage(byte[] data, String contentType, String sourceUrl) {
}
