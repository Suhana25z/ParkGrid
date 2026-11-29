package parkgrid.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import parkgrid.dto.LoginRequest;
import parkgrid.dto.RegisterRequest;
import parkgrid.dto.UserResponse;
import parkgrid.entity.User;
import parkgrid.service.AuthService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    // USER REGISTRATION
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public User register(
            @Valid @RequestBody RegisterRequest request) {

        return authService.register(request);
    }

    // USER LOGIN
    @PostMapping("/login")
    public ResponseEntity<String> login(
            @Valid @RequestBody LoginRequest request) {

        String token = authService.login(request);

        return ResponseEntity.ok(token);
    }

    // ADMIN LOGIN
    @PostMapping("/admin/login")
    public ResponseEntity<String> adminLogin(
            @Valid @RequestBody LoginRequest request) {

        String token = authService.adminLogin(request);

        return ResponseEntity.ok(token);
    }

    // CURRENT USER / ADMIN
    @GetMapping("/me")
    public UserResponse me(Authentication authentication) {

        return authService.getCurrentUser(authentication.getName());
    }
}