package com.ecommerce.user.services;

import com.ecommerce.user.dtos.LoginRequestDto;
import com.ecommerce.user.dtos.LoginResponseDto;
import com.ecommerce.user.dtos.SignupRequestDto;
import com.ecommerce.user.dtos.UserResponseDto;
import com.ecommerce.user.entities.SessionEntity;
import com.ecommerce.user.entities.UserEntity;
import com.ecommerce.user.exceptions.InvalidCredentialsException;
import com.ecommerce.user.exceptions.UserAlreadyExistsException;
import com.ecommerce.user.repositories.RoleRepository;
import com.ecommerce.user.repositories.SessionRepository;
import com.ecommerce.user.repositories.UserRepository;
import java.time.LocalDateTime;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final SessionRepository sessionRepository;
    private final PasswordEncoder passwordEncoder;
    private final long sessionMinutes;

    public AuthService(UserRepository userRepository, RoleRepository roleRepository,
                       SessionRepository sessionRepository, PasswordEncoder passwordEncoder,
                       @Value("${auth.session-minutes:60}") long sessionMinutes) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.sessionRepository = sessionRepository;
        this.passwordEncoder = passwordEncoder;
        this.sessionMinutes = sessionMinutes;
    }

    public UserResponseDto signup(SignupRequestDto request) {
        String email = request.getEmail().trim().toLowerCase();
        if (userRepository.findByEmail(email).isPresent()) {
            throw new UserAlreadyExistsException(email);
        }
        UserEntity user = new UserEntity();
        user.setEmail(email);
        user.setName(request.getName().trim());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        roleRepository.findByName("USER").ifPresent(user.getRoles()::add);
        return UserResponseDto.from(userRepository.save(user));
    }

    /** Checks the password and opens a session. The returned token is replaced by a signed JWT next. */
    public LoginResponseDto login(LoginRequestDto request) {
        UserEntity user = userRepository.findByEmail(request.getEmail().trim().toLowerCase())
                .filter(u -> passwordEncoder.matches(request.getPassword(), u.getPasswordHash()))
                .orElseThrow(InvalidCredentialsException::new);

        SessionEntity session = new SessionEntity();
        session.setUser(user);
        session.setTokenId(UUID.randomUUID().toString());
        session.setExpiresAt(LocalDateTime.now().plusMinutes(sessionMinutes));
        sessionRepository.save(session);
        return new LoginResponseDto(session.getTokenId(), sessionMinutes * 60);
    }
}
