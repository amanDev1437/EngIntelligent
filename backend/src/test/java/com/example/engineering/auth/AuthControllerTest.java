package com.example.engineering.auth;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.util.ReflectionTestUtils;

class AuthControllerTest {
    @Test void registrationCreatesEngineerAndReturnsShortLivedAccessAndRefreshTokens() {
        UserRepository users=mock(UserRepository.class); RoleRepository roles=mock(RoleRepository.class);
        RefreshTokenRepository refresh=mock(RefreshTokenRepository.class); JwtEncoder encoder=mock(JwtEncoder.class); Jwt encoded=mock(Jwt.class);
        when(roles.findByName("ENGINEER")).thenReturn(Optional.of(new Role("ENGINEER")));
        when(users.existsByEmail("dev@example.com")).thenReturn(false);
        when(users.save(any())).thenAnswer(call->{AppUser user=call.getArgument(0);ReflectionTestUtils.setField(user,"id",UUID.randomUUID());return user;});
        when(encoder.encode(any(JwtEncoderParameters.class))).thenReturn(encoded);when(encoded.getTokenValue()).thenReturn("access.jwt.token");
        var controller=new AuthController(users,roles,refresh,encoder);
        var result=controller.register(new AuthController.Credentials("dev@example.com","correct-horse-battery-staple"));
        assertEquals("access.jwt.token",result.get("accessToken"));assertEquals("Bearer",result.get("tokenType"));assertEquals(900,result.get("expiresIn"));
        assertNotNull(result.get("refreshToken"));verify(users).save(argThat(user->user.getEmail().equals("dev@example.com")&&user.getRoles().stream().anyMatch(role->role.getName().equals("ENGINEER"))&& !user.getPasswordHash().equals("correct-horse-battery-staple")));
        verify(refresh).save(any(RefreshToken.class));
    }

    @Test void registrationRejectsDuplicateEmail() {
        UserRepository users=mock(UserRepository.class);RoleRepository roles=mock(RoleRepository.class);RefreshTokenRepository refresh=mock(RefreshTokenRepository.class);JwtEncoder encoder=mock(JwtEncoder.class);
        when(users.existsByEmail("dev@example.com")).thenReturn(true);
        var controller=new AuthController(users,roles,refresh,encoder);
        assertThrows(IllegalArgumentException.class,()->controller.register(new AuthController.Credentials("dev@example.com","correct-horse-battery-staple")));
        verify(users,never()).save(any());
    }
}
