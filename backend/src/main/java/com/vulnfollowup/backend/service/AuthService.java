package com.vulnfollowup.backend.service;

import com.vulnfollowup.backend.dto.LoginRequest;
import com.vulnfollowup.backend.dto.LoginResponse;
import com.vulnfollowup.backend.model.User;
import com.vulnfollowup.backend.repository.UserRepository;
import com.vulnfollowup.backend.security.TokenService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final TokenService tokenService;

    public AuthService(
            AuthenticationManager authenticationManager,
            UserRepository userRepository,
            TokenService tokenService) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.tokenService = tokenService;
    }

    public LoginResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username().trim(), request.password())
        );

        User user = userRepository.findByUsername(request.username().trim())
                .orElseThrow();

        String roleName = user.getRole().getName();
        String token = tokenService.generateToken(user.getUsername(), roleName);

        // Solo registramos usuario y rol; nunca contrasenas ni tokens en logs
        log.info("Login correcto para usuario '{}' con rol {}", user.getUsername(), roleName);
        return new LoginResponse(user.getUsername(), roleName, token, "Bearer", true);
    }
}
