package com.royalprestige.agendamiento.controller;

import com.royalprestige.agendamiento.dto.LoginRequest;
import com.royalprestige.agendamiento.dto.LoginResponse;
import com.royalprestige.agendamiento.model.entity.Usuario;
import com.royalprestige.agendamiento.repository.UsuarioRepository;
import com.royalprestige.agendamiento.security.JwtService;
import jakarta.validation.Valid;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UsuarioRepository usuarioRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthController(UsuarioRepository usuarioRepo, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.usuarioRepo = usuarioRepo;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest req) {
        Usuario u = usuarioRepo.findByUsernameIgnoreCase(req.usuario().trim())
            .or(() -> usuarioRepo.findByCorreoIgnoreCase(req.usuario().trim()))
            .orElseThrow(() -> new IllegalArgumentException("Usuario o contraseña incorrectos"));

        if (!Boolean.TRUE.equals(u.getActivo())) {
            throw new SecurityException("El usuario se encuentra inactivo");
        }
        if (!passwordEncoder.matches(req.password(), u.getPasswordHash())) {
            throw new IllegalArgumentException("Usuario o contraseña incorrectos");
        }

        String token = jwtService.generateToken(u.getIdUsuario(), u.getUsername(), u.getRol().name());
        return new LoginResponse(
            token,
            u.getIdUsuario(),
            u.getNombreCompleto(),
            u.getUsername(),
            u.getRol().name(),
            u.getRango().name(),
            Boolean.TRUE.equals(u.getEsPrincipal()),
            u.getDistribucion().getIdDistribucion(),
            u.getDistribucion().getNombreDistribucion()
        );
    }
}
