package com.app.api_coffee.controller;

import com.app.api_coffee.dto.user.*;
import com.app.api_coffee.security.AuthUser;
import com.app.api_coffee.security.JwtUtil;
import com.app.api_coffee.service.PasswordResetService;
import com.app.api_coffee.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Controller
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private  final PasswordResetService passwordResetService;
    private final UserService userService;
    private final JwtUtil jwtUtil;

    @PostMapping(value = "/register", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UserResponseDTO> register(@Valid @ModelAttribute UserRequestDTO request) {
        UserResponseDTO response = userService.register(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponseDTO> login(@Valid @RequestBody LoginRequestDTO requestDTO) {
        return ResponseEntity.ok(userService.login(requestDTO));
    }

    // Dados do PRÓPRIO usuário (inclui e-mail). O id vem do token, nunca da URL.
    @GetMapping("/me/dashboard")
    public ResponseEntity<UserDashboardDTO> getDashboard(@AuthenticationPrincipal AuthUser user) {
        return ResponseEntity.ok(userService.getUserDashboard(user.id()));
    }

    // Perfil público de qualquer usuário (sem e-mail)
    @GetMapping("/{id}")
    public ResponseEntity<PublicUserDTO> getUser(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getPublicUserById(id));
    }

    // Endpoints de recupração de senha
    @PostMapping("forgot-password")
    public ResponseEntity<Map<String, String>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequestDTO requestDTO) {
        passwordResetService.requestReset(requestDTO.email());
        return ResponseEntity.ok(Map.of(
                "message", "Se o e-mail estiver cadastrado, enviaremos as instruções"
        ));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Void> resetPassword(
            @Valid @RequestBody ResetPasswordRequestDTO requestDTO
    ) {
        passwordResetService.resetPassword(requestDTO.token(), requestDTO.newPassword());
        return ResponseEntity.noContent().build();
    }
}
