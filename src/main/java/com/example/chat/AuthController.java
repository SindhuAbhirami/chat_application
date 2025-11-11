package com.example.chat;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> payload) {
        try {
            String name = payload.get("name");
            String phoneNumber = payload.get("phoneNumber");
            String username = payload.get("username");
            String password = payload.get("password");

            if (name == null || phoneNumber == null || username == null || password == null ||
                name.isEmpty() || phoneNumber.isEmpty() || username.isEmpty() || password.isEmpty()) {
                return new ResponseEntity<>("All fields are required for registration.", HttpStatus.BAD_REQUEST);
            }

            User newUser = authService.register(name, phoneNumber, username, password);
            // Return only necessary user info, not password hash
            return new ResponseEntity<>(Map.of(
                "id", newUser.getId(),
                "username", newUser.getUsername(),
                "name", newUser.getName(),
                "phoneNumber", newUser.getPhoneNumber()
            ), HttpStatus.CREATED);
        } catch (IllegalArgumentException e) {
            return new ResponseEntity<>(e.getMessage(), HttpStatus.CONFLICT); // Username or phone exists
        } catch (Exception e) {
            System.err.println("Registration failed: " + e.getMessage());
            return new ResponseEntity<>("Registration failed: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> payload) {
        try {
            String username = payload.get("username");
            String password = payload.get("password");

            if (username == null || password == null || username.isEmpty() || password.isEmpty()) {
                return new ResponseEntity<>("Username and password are required.", HttpStatus.BAD_REQUEST);
            }

            User user = authService.login(username, password);
            // Return only necessary user info, not password hash
            return new ResponseEntity<>(Map.of(
                "id", user.getId(),
                "username", user.getUsername(),
                "name", user.getName(),
                "phoneNumber", user.getPhoneNumber()
            ), HttpStatus.OK);
        } catch (IllegalArgumentException e) {
            return new ResponseEntity<>(e.getMessage(), HttpStatus.UNAUTHORIZED); // Invalid credentials
        } catch (Exception e) {
            System.err.println("Login failed: " + e.getMessage());
            return new ResponseEntity<>("Login failed: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}