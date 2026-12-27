package com.krikbuzz.security;

/** The logged-in user, taken from a verified JWT. */
public record AuthUser(Long id, String username, String role) { }
