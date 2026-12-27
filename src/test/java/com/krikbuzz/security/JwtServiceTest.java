package com.krikbuzz.security;

import com.krikbuzz.entity.Role;
import com.krikbuzz.entity.User;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {
    private static final String SECRET = "unit-test-secret-unit-test-secret-123";

    private User user() {
        User user = new User("Demo User", "demo@test.local", "hash", Role.FAN);
        ReflectionTestUtils.setField(user, "id", 7L);
        return user;
    }

    @Test
    void validTokenCarriesIdAndRole() {
        JwtService jwt = new JwtService(SECRET, 5);
        AuthUser verified = jwt.verify(jwt.create(user()));
        assertEquals(7L, verified.id().longValue());
        assertEquals("FAN", verified.role());
    }

    @Test
    void expiredAndForeignTokensAreRejected() {
        JwtService expired = new JwtService(SECRET, -5);
        assertThrows(ExpiredJwtException.class, () -> expired.verify(expired.create(user())));
        String foreign = new JwtService("another-secret-another-secret-12345", 5).create(user());
        assertThrows(JwtException.class, () -> new JwtService(SECRET, 5).verify(foreign));
    }
}
