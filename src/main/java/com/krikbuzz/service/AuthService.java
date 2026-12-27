package com.krikbuzz.service;

import com.krikbuzz.domain.SlidingWindowRateLimiter;
import com.krikbuzz.dto.Requests;
import com.krikbuzz.dto.Views.AuthView;
import com.krikbuzz.dto.Views.UserView;
import com.krikbuzz.entity.Role;
import com.krikbuzz.entity.User;
import com.krikbuzz.exception.ApiException;
import com.krikbuzz.repository.UserRepository;
import com.krikbuzz.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final String adminEmail;
    private final SlidingWindowRateLimiter loginLimit =
            new SlidingWindowRateLimiter(10, 60_000, System::currentTimeMillis);

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt,
                       @Value("${app.admin.email}") String adminEmail) {
        this.adminEmail = adminEmail;
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    public AuthView signup(Requests.Signup request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String name = request.name().trim();
        if (name.length() < 2) throw new ApiException(HttpStatus.BAD_REQUEST, "name: at least 2 characters");
        // BCrypt only reads 72 bytes, and non-English characters take more than one byte.
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "password: too long");
        }
        // The admin account is reserved, so a fan cannot take its name or email.
        if (name.equalsIgnoreCase("admin") || email.equalsIgnoreCase(adminEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "That name or email is reserved");
        }
        if (users.existsByEmail(email)) throw new ApiException(HttpStatus.CONFLICT, "Email is already registered");
        // Public signup can only create fans. Admins come from server configuration.
        User user = users.save(new User(name, email, encoder.encode(request.password()), Role.FAN));
        return response(user);
    }

    public AuthView login(Requests.Login request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (!loginLimit.tryAcquire(email)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Too many attempts, wait a minute");
        }
        User user = users.findByEmail(email)
                .filter(u -> encoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Wrong email or password"));
        return response(user);
    }

    public UserView me(Long id) {
        return users.findById(id).map(AuthService::view)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Please log in"));
    }

    private AuthView response(User user) { return new AuthView(jwt.create(user), view(user)); }

    private static UserView view(User u) {
        return new UserView(u.getId(), u.getUsername(), u.getUsername(), u.getEmail(), u.getRole().name());
    }
}
