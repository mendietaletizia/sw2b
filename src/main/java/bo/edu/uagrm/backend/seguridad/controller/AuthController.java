package bo.edu.uagrm.backend.seguridad.controller;

import bo.edu.uagrm.backend.dto.auth.LoginRequest;
import bo.edu.uagrm.backend.dto.auth.LoginResponse;
import bo.edu.uagrm.backend.seguridad.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * CU1 - Iniciar sesión.
 *
 * Expone un login básico que devuelve un token y el usuario (con rol y área) para
 * que el frontend pueda redirigir según el rol.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request.correo(), request.password());
    }
}

