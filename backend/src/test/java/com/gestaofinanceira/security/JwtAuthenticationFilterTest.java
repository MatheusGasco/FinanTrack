
package com.gestaofinanceira.security;

import com.gestaofinanceira.modules.user.Role;
import com.gestaofinanceira.modules.user.User;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtAuthenticationFilterTest {

    private JwtTokenProvider tokenProvider;
    private CustomUserDetailsService userDetailsService;
    private JwtAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();

        tokenProvider = mock(JwtTokenProvider.class);
        userDetailsService = mock(CustomUserDetailsService.class);

        filter = new JwtAuthenticationFilter(
                tokenProvider,
                userDetailsService
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void deveAutenticarUsuarioComTokenValido() throws Exception {
        String token = "token-valido";

        User user = User.builder()
                .id(UUID.randomUUID())
                .name("Usuario Teste")
                .email("teste@email.com")
                .password("senha-ficticia")
                .role(Role.ROLE_USER)
                .build();

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);

        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        when(tokenProvider.validateToken(token)).thenReturn(true);
        when(tokenProvider.getUsernameFromToken(token))
                .thenReturn("teste@email.com");
        when(userDetailsService.loadUserByUsername("teste@email.com"))
                .thenReturn(user);

        filter.doFilterInternal(request, response, chain);

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        assertNotNull(authentication);
        assertEquals("teste@email.com", authentication.getName());
        assertEquals(user, authentication.getPrincipal());
        assertSame(request, chain.getRequest());

        verify(tokenProvider).validateToken(token);
        verify(userDetailsService).loadUserByUsername("teste@email.com");
    }

    @Test
    void deveContinuarRequisicaoQuandoNaoExistirToken() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilterInternal(request, response, chain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertSame(request, chain.getRequest());

        verify(tokenProvider, never()).validateToken(anyString());
        verifyNoInteractions(userDetailsService);
    }

    @Test
    void deveIgnorarCabecalhoQueNaoComecaComBearer() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Basic token-invalido");

        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilterInternal(request, response, chain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertSame(request, chain.getRequest());

        verify(tokenProvider, never()).validateToken(anyString());
        verifyNoInteractions(userDetailsService);
    }

    @Test
    void deveContinuarRequisicaoQuandoTokenForInvalido() throws Exception {
        String token = "token-invalido";

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);

        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        when(tokenProvider.validateToken(token)).thenReturn(false);

        filter.doFilterInternal(request, response, chain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertSame(request, chain.getRequest());

        verify(tokenProvider).validateToken(token);
        verifyNoInteractions(userDetailsService);
    }
}
