package com.example.pictures.picture;

public class UnknownAnimalException extends RuntimeException {

    public UnknownAnimalException(String value) {
        super("Unknown animal '" + value + "'. Use one of: cat, dog, bear.");
    }
}
