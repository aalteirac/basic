package com.example.pictures.picture;

import java.util.Locale;

public enum Animal {
    CAT, DOG, BEAR;

    /** The lowercase name used in URLs, JSON and the database. */
    public String code() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Animal parse(String value) {
        for (Animal animal : values()) {
            if (animal.code().equalsIgnoreCase(value)) {
                return animal;
            }
        }
        throw new UnknownAnimalException(value);
    }
}
