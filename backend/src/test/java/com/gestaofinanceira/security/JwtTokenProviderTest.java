
package com.gestaofinanceira.security;

import com.gestaofinanceira.modules.user.User;
import com.gestaofinanceira.modules.user.Role;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenProviderTest {

    private static final String TEST_SECRET =
            "chave-ficticia-exclusiva-para-testes-jwt-12345678901234567890";

    private JwtTokenProvider provider;
    private UserDetails userDetails;

    @BeforeEach
    void setUp() {
        provider = new JwtTokenProvider();

        ReflectionTestUtils.setField(provider, "secretKey", TEST_SECRET);
        ReflectionTestUtils.setField(provider, "jwtExpirationInMs", 3600000L);

        userDetails = User.builder()
                .id(UUID.randomUUID())
                .name("Usuario Teste")
                .email("teste@email.com")
                .password("senha-ficticia")
                .role(Role.ROLE_USER)
                .build();
    }

    @Test
    void deveGerarTokenComSucesso() {
        String token = provider.generateToken(userDetails);

        assertNotNull(token);
        assertFalse(token.isBlank());
        assertTrue(provider.validateToken(token));
    }

    @Test
    void deveGerarTokenComInformacoesAdicionais() {
        String token = provider.generateToken(
                userDetails,
                Map.of("role", "ROLE_USER")
        );

        assertNotNull(token);
        assertEquals("teste@email.com", provider.getUsernameFromToken(token));
        assertEquals(
                "ROLE_USER",
                provider.extractClaim(token, claims -> claims.get("role", String.class))
        );
    }

    @Test
    void deveExtrairEmailDoToken() {
        String token = provider.generateToken(userDetails);

        String email = provider.getUsernameFromToken(token);

        assertEquals("teste@email.com", email);
    }

    @Test
    void deveValidarTokenLegitimo() {
        String token = provider.generateToken(userDetails);

        assertTrue(provider.validateToken(token));
    }

    @Test
    void naoDeveValidarTokenInvalido() {
        assertFalse(provider.validateToken("token-invalido"));
    }

    @Test
    void naoDeveValidarTokenExpirado() {
        Date now = new Date();
        Date expiration = new Date(now.getTime() - 1000);

        String token = Jwts.builder()
                .subject("teste@email.com")
                .issuedAt(new Date(now.getTime() - 5000))
                .expiration(expiration)
                .signWith(Keys.hmacShaKeyFor(
                        TEST_SECRET.getBytes(StandardCharsets.UTF_8)
                ))
                .compact();

        assertFalse(provider.validateToken(token));
    }
}
