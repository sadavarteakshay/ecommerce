package com.ecommerce.user.services;

import com.ecommerce.user.dtos.LoginRequestDto;
import com.ecommerce.user.dtos.LoginResponseDto;
import com.ecommerce.user.dtos.SignupRequestDto;
import com.ecommerce.user.dtos.UserResponseDto;
import com.ecommerce.user.entities.SessionEntity;
import com.ecommerce.user.entities.UserEntity;
import com.ecommerce.user.exceptions.InvalidCredentialsException;
import com.ecommerce.user.exceptions.InvalidTokenException;
import com.ecommerce.user.exceptions.UserAlreadyExistsException;
import com.ecommerce.user.repositories.RoleRepository;
import com.ecommerce.user.repositories.SessionRepository;
import com.ecommerce.user.repositories.UserRepository;
import com.ecommerce.user.events.DomainEvent;
import com.ecommerce.user.events.UserSignedUp;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.oauth2.jwt.Jwt;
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
    private final JwtService jwtService;
    private final long sessionMinutes;
    private final ApplicationEventPublisher events;

    public AuthService(UserRepository userRepository, RoleRepository roleRepository,
                       SessionRepository sessionRepository, PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       ApplicationEventPublisher events,
                       @Value("${auth.session-minutes:60}") long sessionMinutes) {
        this.events = events;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.sessionRepository = sessionRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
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
        UserEntity saved = userRepository.save(user);
        events.publishEvent(new DomainEvent("user.signed-up", saved.getId().toString(),
                new UserSignedUp(saved.getId().toString(), saved.getEmail(), saved.getName())));
        return UserResponseDto.from(saved);
    }

    /** Checks the password, opens a session row and returns a signed JWT whose jti is that session's id. */
    public LoginResponseDto login(LoginRequestDto request) {
        UserEntity user = userRepository.findByEmail(request.getEmail().trim().toLowerCase())
                .filter(u -> passwordEncoder.matches(request.getPassword(), u.getPasswordHash()))
                .orElseThrow(InvalidCredentialsException::new);

        SessionEntity session = new SessionEntity();
        session.setUser(user);
        session.setTokenId(UUID.randomUUID().toString());
        session.setExpiresAt(LocalDateTime.now().plusMinutes(sessionMinutes));
        sessionRepository.save(session);
        String token = jwtService.issue(user, session.getTokenId(), java.time.Instant.now(),
                session.getExpiresAt().atZone(ZoneId.systemDefault()).toInstant());
        return new LoginResponseDto(token, sessionMinutes * 60);
    }

    /** A token is valid when its signature and expiry check out and its session has not been ended. */
    @Transactional(readOnly = true)
    public UserResponseDto validate(String token) {
        return UserResponseDto.from(activeSession(token).getUser());
    }

    public void logout(String token) {
        SessionEntity session = activeSession(token);
        session.setActive(false);
        sessionRepository.save(session);
    }

    private SessionEntity activeSession(String token) {
        Jwt jwt = jwtService.parse(token);
        return sessionRepository.findByTokenId(jwt.getId())
                .filter(s -> s.isActive() && s.getExpiresAt().isAfter(LocalDateTime.now()))
                .orElseThrow(() -> new InvalidTokenException("Session has ended"));
    }
}
