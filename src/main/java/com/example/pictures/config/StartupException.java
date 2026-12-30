package com.example.pictures.config;

/** A setup problem that stops the app, with advice on how to fix it. */
public class StartupException extends RuntimeException {

    private final String action;

    public StartupException(String description, String action) {
        super(description);
        this.action = action;
    }

    public String action() {
        return action;
    }
}
