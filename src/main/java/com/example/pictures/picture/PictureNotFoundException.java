package com.example.pictures.picture;

public class PictureNotFoundException extends RuntimeException {

    public PictureNotFoundException(Animal animal) {
        super("No " + animal.code() + " picture is stored yet. Fetch one first.");
    }
}
