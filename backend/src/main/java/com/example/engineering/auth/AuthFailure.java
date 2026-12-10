package com.example.engineering.auth;

public class AuthFailure extends RuntimeException {
    public AuthFailure() {
        super("Invalid email or password");
    }
}
