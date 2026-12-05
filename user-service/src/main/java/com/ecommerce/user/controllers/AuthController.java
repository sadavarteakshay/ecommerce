package com.ecommerce.user.controllers;

import com.ecommerce.user.dtos.LoginRequestDto;
import com.ecommerce.user.dtos.LoginResponseDto;
import com.ecommerce.user.dtos.SignupRequestDto;
import com.ecommerce.user.dtos.TokenRequestDto;
import com.ecommerce.user.dtos.UserResponseDto;
import com.ecommerce.user.services.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/signup")
    public ResponseEntity<UserResponseDto> signup(@Valid @RequestBody SignupRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.signup(request));
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponseDto> login(@Valid @RequestBody LoginRequestDto request) {
        return ResponseEntity.ok(authService.login(request));
    }

    /** Used by other services (and clients) to check a token and see who it belongs to. */
    @PostMapping("/validate")
    public ResponseEntity<UserResponseDto> validate(@Valid @RequestBody TokenRequestDto request) {
        return ResponseEntity.ok(authService.validate(request.getToken()));
    }

    /** Ends the session behind the token; the token stops validating immediately. */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody TokenRequestDto request) {
        authService.logout(request.getToken());
        return ResponseEntity.noContent().build();
    }
}
