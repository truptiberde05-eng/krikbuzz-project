package com.krikbuzz.controller;

import com.krikbuzz.dto.Requests;
import com.krikbuzz.dto.Views.*;
import com.krikbuzz.security.AuthUser;
import com.krikbuzz.service.AuthService;
import com.krikbuzz.service.PredictionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class AuthController {
    private final AuthService auth;
    private final PredictionService predictions;

    public AuthController(AuthService auth, PredictionService predictions) {
        this.auth = auth;
        this.predictions = predictions;
    }

    @PostMapping("/auth/signup")
    @ResponseStatus(HttpStatus.CREATED)
    AuthView signup(@Valid @RequestBody Requests.Signup request) { return auth.signup(request); }

    @PostMapping("/auth/login")
    AuthView login(@Valid @RequestBody Requests.Login request) { return auth.login(request); }

    @GetMapping("/me")
    UserView me(@AuthenticationPrincipal AuthUser user) { return auth.me(user.id()); }

    @GetMapping("/me/predictions")
    List<PredictionView> myPredictions(@AuthenticationPrincipal AuthUser user) { return predictions.mine(user.id()); }
}
