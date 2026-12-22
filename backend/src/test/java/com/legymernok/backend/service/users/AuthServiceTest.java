package com.legymernok.backend.service.users;

import com.legymernok.backend.dto.cadet.CadetResponse;
import com.legymernok.backend.dto.user.LoginRequest;
import com.legymernok.backend.dto.user.LoginResponse;
import com.legymernok.backend.dto.user.RegisterRequest;
import com.legymernok.backend.dto.user.RegisterResponse;
import com.legymernok.backend.exception.*;
import com.legymernok.backend.integration.GiteaService;
import com.legymernok.backend.model.audience.Audience;
import com.legymernok.backend.model.auth.Permission;
import com.legymernok.backend.model.auth.Role;
import com.legymernok.backend.model.cadet.Cadet;
import com.legymernok.backend.model.cadet.GuardianConsentStatus;
import com.legymernok.backend.repository.auth.RoleRepository;
import com.legymernok.backend.repository.cadet.CadetRepository;
import com.legymernok.backend.security.JwtService;
import com.legymernok.backend.service.featureflag.FeatureFlagService;
import com.legymernok.backend.service.user.AuthService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Year;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private CadetRepository cadetRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private GiteaService giteaService;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private FeatureFlagService featureFlagService;

    @InjectMocks
    private AuthService authService;

    @Test
    void login_Success() {
        LoginRequest request = new LoginRequest();
        request.setUsername("han");
        request.setPassword("solo");
        Cadet cadet = Cadet.builder().username("han").passwordHash("hashed_solo").build();
        when(cadetRepository.findByUsername("han")).thenReturn(Optional.of(cadet));
        when(passwordEncoder.matches("solo", "hashed_solo")).thenReturn(true);
        when(jwtService.generateToken(cadet)).thenReturn("fake-jwt-token");
        LoginResponse response = authService.login(request);
        assertNotNull(response);
        assertEquals("fake-jwt-token", response.getToken());
    }

    @Test
    void login_UserNotFound_ThrowsException() {
        LoginRequest request = new LoginRequest();
        request.setUsername("unknown");
        when(cadetRepository.findByUsername("unknown")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> authService.login(request));
    }

    @Test
    void login_WrongPassword_ThrowsException() {
        LoginRequest request = new LoginRequest();
        request.setUsername("han");
        request.setPassword("wrong");
        Cadet cadet = Cadet.builder().username("han").passwordHash("hashed_solo").build();
        when(cadetRepository.findByUsername("han")).thenReturn(Optional.of(cadet));
        when(passwordEncoder.matches("wrong", "hashed_solo")).thenReturn(false);
        assertThrows(BadCredentialsException.class, () -> authService.login(request));
    }

    @Test
    void register_Success() {
        // Arrange
        RegisterRequest request = new RegisterRequest();
        request.setUsername("newuser");
        request.setEmail("new@example.com");
        request.setPassword("password");
        request.setFullName("New User");

        Role role = Role.builder().name("ROLE_CADET").build();

        when(cadetRepository.existsByUsername("newuser")).thenReturn(false);
        when(cadetRepository.existsByEmail("new@example.com")).thenReturn(false);
        when(giteaService.createGiteaUser("newuser", "new@example.com", "password")).thenReturn(
                100L);
        when(roleRepository.findByName("ROLE_CADET")).thenReturn(Optional.of(role));
        when(passwordEncoder.encode("password")).thenReturn("hashed_password");

        when(cadetRepository.save(any(Cadet.class))).thenAnswer(invocation -> {
            Cadet c = invocation.getArgument(0);
            c.setId(UUID.randomUUID());
            return c;
        });

        when(jwtService.generateToken(any(Cadet.class))).thenReturn("jwt_token");

        // Act
        RegisterResponse response = authService.register(request);

        // Assert
        assertNotNull(response);
        assertEquals("newuser", response.getUsername());
        assertEquals("new@example.com", response.getEmail());
        assertEquals("jwt_token", response.getToken());

        verify(giteaService).createGiteaUser("newuser", "new@example.com", "password");
        ArgumentCaptor<Cadet> captor = ArgumentCaptor.forClass(Cadet.class);
        verify(cadetRepository).save(captor.capture());
        assertEquals(Audience.ENGINEER, captor.getValue().getAudience());
        assertNull(captor.getValue().getBirthYear());
        assertEquals(GuardianConsentStatus.NOT_REQUIRED, captor.getValue().getGuardianConsentStatus());
    }

    @Test
    void register_AcademyMinor_ShouldStoreAudienceAndPendingConsent() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("kid");
        request.setEmail("kid@example.com");
        request.setPassword("password");
        request.setAudience(Audience.ACADEMY);
        request.setBirthYear((short) (Year.now().getValue() - 12));

        when(featureFlagService.isEnabled("navigator_academy")).thenReturn(true);
        stubSuccessfulRegistration("kid", "kid@example.com");

        authService.register(request);

        ArgumentCaptor<Cadet> captor = ArgumentCaptor.forClass(Cadet.class);
        verify(cadetRepository).save(captor.capture());
        assertEquals(Audience.ACADEMY, captor.getValue().getAudience());
        assertEquals(request.getBirthYear(), captor.getValue().getBirthYear());
        assertEquals(GuardianConsentStatus.PENDING, captor.getValue().getGuardianConsentStatus());
    }

    @Test
    void register_AdultWithBirthYear_ShouldNotRequireConsent() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("adult");
        request.setEmail("adult@example.com");
        request.setPassword("password");
        request.setBirthYear((short) (Year.now().getValue() - 30));

        stubSuccessfulRegistration("adult", "adult@example.com");

        authService.register(request);

        ArgumentCaptor<Cadet> captor = ArgumentCaptor.forClass(Cadet.class);
        verify(cadetRepository).save(captor.capture());
        assertEquals(Audience.ENGINEER, captor.getValue().getAudience());
        assertEquals(GuardianConsentStatus.NOT_REQUIRED, captor.getValue().getGuardianConsentStatus());
    }

    @Test
    void register_AcademyWhenFlagDisabled_ShouldRejectBeforeCreatingAnything() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("kid");
        request.setEmail("kid@example.com");
        request.setPassword("password");
        request.setAudience(Audience.ACADEMY);
        request.setBirthYear((short) (Year.now().getValue() - 12));

        when(cadetRepository.existsByUsername("kid")).thenReturn(false);
        when(cadetRepository.existsByEmail("kid@example.com")).thenReturn(false);
        when(featureFlagService.isEnabled("navigator_academy")).thenReturn(false);

        assertThrows(InvalidRequestException.class, () -> authService.register(request));

        verify(giteaService, never()).createGiteaUser(any(), any(), any());
        verify(cadetRepository, never()).save(any());
    }

    @Test
    void register_EngineerWhenFlagDisabled_ShouldNotCheckFlag() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("student");
        request.setEmail("student@example.com");
        request.setPassword("password");

        stubSuccessfulRegistration("student", "student@example.com");

        authService.register(request);

        verifyNoInteractions(featureFlagService);
    }

    private void stubSuccessfulRegistration(String username, String email) {
        when(cadetRepository.existsByUsername(username)).thenReturn(false);
        when(cadetRepository.existsByEmail(email)).thenReturn(false);
        when(giteaService.createGiteaUser(username, email, "password")).thenReturn(100L);
        when(roleRepository.findByName("ROLE_CADET")).thenReturn(Optional.of(Role.builder().name("ROLE_CADET").build()));
        when(passwordEncoder.encode("password")).thenReturn("hashed_password");
        when(cadetRepository.save(any(Cadet.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtService.generateToken(any(Cadet.class))).thenReturn("jwt_token");
    }

    @Test
    void register_UsernameExists_ThrowsException() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("existing");

        when(cadetRepository.existsByUsername("existing")).thenReturn(true);

        assertThrows(ResourceConflictException.class, () -> authService.register(request));

        verify(giteaService, never()).createGiteaUser(any(), any(), any());
        verify(cadetRepository, never()).save(any());
    }

    @Test
    void register_EmailExists_ThrowsException() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("newuser");
        request.setEmail("existing@example.com");

        when(cadetRepository.existsByUsername("newuser")).thenReturn(false);
        when(cadetRepository.existsByEmail("existing@example.com")).thenReturn(true);

        assertThrows(ResourceConflictException.class, () -> authService.register(request));

        verify(giteaService, never()).createGiteaUser(any(), any(), any());
        verify(cadetRepository, never()).save(any());
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getCurrentUser_ReturnsRoleNamesAndPermissionsSeparately() {
        Permission create = Permission.builder().name("mission:create").build();
        Permission read = Permission.builder().name("mission:read").build();
        Role cadetRole = Role.builder().name("ROLE_CADET").permissions(Set.of(create, read)).build();
        Cadet cadet = Cadet.builder().username("han").roles(Set.of(cadetRole)).build();
        when(cadetRepository.findByUsername("han")).thenReturn(Optional.of(cadet));
        SecurityContextHolder.setContext(new SecurityContextImpl(
                new UsernamePasswordAuthenticationToken("han", null, List.of())));

        CadetResponse response = authService.getCurrentUser();

        assertEquals(Set.of("ROLE_CADET"), response.getRoles());
        assertEquals(Set.of("mission:create", "mission:read"), response.getPermissions());
    }
}
