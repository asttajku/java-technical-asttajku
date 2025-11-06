package com.infinum.technical.marketplace.service;

import com.infinum.technical.marketplace.controller.dto.AuthenticationRequest;
import com.infinum.technical.marketplace.controller.dto.AuthenticationResponse;
import com.infinum.technical.marketplace.controller.dto.RegisterRequest;
import com.infinum.technical.marketplace.exception.UserExistsException;
import com.infinum.technical.marketplace.model.Role;
import com.infinum.technical.marketplace.model.User;
import com.infinum.technical.marketplace.repository.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthenticationService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthenticationService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService, AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
    }

    public AuthenticationResponse register(RegisterRequest request) {
        checkConstraints(request);
        User user = new User(
                request.username(),
                request.email(),
                passwordEncoder.encode(request.password()),
                Role.USER,
                request.phoneNumber()
        );
        userRepository.save(user);
        String jwtToken = jwtService.generateToken(user);
        return new AuthenticationResponse(jwtToken);
    }

    public AuthenticationResponse registerAdmin(RegisterRequest request) {
        checkConstraints(request);
        User user = new User(
                request.username(),
                request.email(),
                passwordEncoder.encode(request.password()),
                Role.ADMIN,
                request.phoneNumber()
        );
        userRepository.save(user);
        String jwtToken = jwtService.generateToken(user);
        return new AuthenticationResponse(jwtToken);
    }

    public AuthenticationResponse login(AuthenticationRequest request) {
        Authentication user = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );
        String jwtToken = jwtService.generateToken((UserDetails) user.getPrincipal());
        return new AuthenticationResponse(jwtToken);
    }

    private void checkConstraints(RegisterRequest request) {
        if (userRepository.findByEmail(request.email()).isPresent()) {
            throw new UserExistsException("Email already in use");
        }
        if (userRepository.findByUsername(request.username()).isPresent()) {
            throw new UserExistsException("Username already in use");
        }
        if (userRepository.findByPhoneNumber(request.phoneNumber()).isPresent()) {
            throw new UserExistsException("Phone number already in use");
        }
    }

}
