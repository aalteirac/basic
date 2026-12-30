package com.example.pictures.upstream;

import java.util.Arrays;
import java.util.Optional;

/** Recognises images by their first bytes, because the Content-Type header can be wrong. */
final class ImageType {

    private ImageType() {
    }

    static Optional<String> detect(byte[] data) {
        if (matches(data, 0, 0xFF, 0xD8, 0xFF)) {
            return Optional.of("image/jpeg");
        }
        if (matches(data, 0, 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n')) {
            return Optional.of("image/png");
        }
        if (matches(data, 0, 'G', 'I', 'F', '8')) {
            return Optional.of("image/gif");
        }
        if (matches(data, 0, 'R', 'I', 'F', 'F') && matches(data, 8, 'W', 'E', 'B', 'P')) {
            return Optional.of("image/webp");
        }
        return Optional.empty();
    }

    private static boolean matches(byte[] data, int offset, int... signature) {
        byte[] expected = new byte[signature.length];
        for (int i = 0; i < signature.length; i++) {
            expected[i] = (byte) signature[i];
        }
        int end = offset + expected.length;
        return data.length >= end && Arrays.equals(data, offset, end, expected, 0, expected.length);
    }
}
