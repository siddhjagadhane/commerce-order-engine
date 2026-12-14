package com.siddharth.commerce_order_engine.service;

import com.siddharth.commerce_order_engine.dto.AuthResponse;
import com.siddharth.commerce_order_engine.dto.LoginRequest;
import com.siddharth.commerce_order_engine.dto.RegisterRequest;
import com.siddharth.commerce_order_engine.model.Role;
import com.siddharth.commerce_order_engine.model.User;
import com.siddharth.commerce_order_engine.repository.UserRepository;
import com.siddharth.commerce_order_engine.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new IllegalArgumentException("Email already registered:" + request.email());
        }
        Role assignRole = (request.role() != null) ? request.role() : Role.ROLE_CUSTOMER;

        User user = User.builder()
                .fullName(request.fullName())
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .role(assignRole)
                .build();

        userRepository.save(user);
        String token = jwtService.generateToken(user);
        return  new AuthResponse(token, user.getEmail(),user.getRole().name());
    }

    public AuthResponse login (LoginRequest request){
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );

        User user = userRepository.findByEmail(request.email())
                .orElseThrow(()-> new IllegalArgumentException("Invalid credentials"));
        String token = jwtService.generateToken(user);
        return new AuthResponse(token, user.getEmail(), user.getRole().name());
    }
}
