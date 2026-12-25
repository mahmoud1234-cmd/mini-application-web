package com.example.mini_application_web.service;

public class EntrepreneurNotFoundException extends RuntimeException {
    public EntrepreneurNotFoundException() {
        super("Cet entrepreneur n'existe plus.");
    }
}
