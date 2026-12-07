
package com.gestaofinanceira.modules.auth;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.gestaofinanceira.modules.category.Category;
import com.gestaofinanceira.modules.category.CategoryRepository;
import com.gestaofinanceira.modules.user.Role;
import com.gestaofinanceira.modules.user.User;
import com.gestaofinanceira.modules.user.UserRepository;
import com.gestaofinanceira.modules.verification.EmailVerificationService;
import com.gestaofinanceira.security.JwtTokenProvider;
import com.gestaofinanceira.shared.exception.BusinessException;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.javanet.NetHttpTransport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.security.GeneralSecurityException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider tokenProvider;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private EmailVerificationService emailVerificationService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(
                userRepository,
                categoryRepository,
                passwordEncoder,
                tokenProvider,
                authenticationManager,
                emailVerificationService,
                ""
        );
    }

    @Test
    void deveCadastrarUsuarioComSucesso() {
        RegisterRequest request = new RegisterRequest(
                " Matheus Gasco ",
                " MATHEUS@EMAIL.COM ",
                "123456"
        );

        when(userRepository.existsByEmail("matheus@email.com"))
                .thenReturn(false);
        when(passwordEncoder.encode("123456"))
                .thenReturn("senha-criptografada");
        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RegisterResponse response = authService.register(request);

        assertNotNull(response);
        assertEquals(
                "Cadastro realizado! Confirme seu e-mail para liberar o acesso.",
                response.getMessage()
        );

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());

        User savedUser = captor.getValue();

        assertEquals("Matheus Gasco", savedUser.getName());
        assertEquals("matheus@email.com", savedUser.getEmail());
        assertEquals("senha-criptografada", savedUser.getPassword());
        assertEquals(Role.ROLE_USER, savedUser.getRole());
        assertFalse(savedUser.getEmailVerified());

        ArgumentCaptor<List<Category>> categoriesCaptor =
                ArgumentCaptor.forClass(List.class);

        verify(categoryRepository).saveAll(categoriesCaptor.capture());

        assertEquals(11, categoriesCaptor.getValue().size());
        verify(emailVerificationService).createVerificationLink(savedUser);
    }

    @Test
    void naoDeveCadastrarUsuarioComEmailExistente() {
        RegisterRequest request = new RegisterRequest(
                "Matheus",
                "matheus@email.com",
                "123456"
        );

        when(userRepository.existsByEmail("matheus@email.com"))
                .thenReturn(true);

        assertThrows(
                BusinessException.class,
                () -> authService.register(request)
        );

        verify(userRepository, never()).save(any(User.class));
        verify(categoryRepository, never()).saveAll(anyList());
        verify(emailVerificationService, never())
                .createVerificationLink(any(User.class));
    }

    @Test
    void deveNormalizarEmailENomeAoCadastrar() {
        RegisterRequest request = new RegisterRequest(
                "  Matheus  ",
                "  MATHEUS@EMAIL.COM  ",
                "123456"
        );

        when(userRepository.existsByEmail("matheus@email.com"))
                .thenReturn(false);
        when(passwordEncoder.encode(anyString()))
                .thenReturn("senha");
        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        authService.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());

        assertEquals("Matheus", captor.getValue().getName());
        assertEquals("matheus@email.com", captor.getValue().getEmail());
    }

    @Test
    void deveReenviarVerificacaoParaUsuarioExistente() {
        User user = criarUsuario("matheus@email.com", false);

        when(userRepository.findByEmail("matheus@email.com"))
                .thenReturn(Optional.of(user));

        authService.resendVerification(" MATHEUS@EMAIL.COM ");

        verify(emailVerificationService).resendVerificationLink(user);
    }

    @Test
    void naoDeveReenviarVerificacaoParaUsuarioInexistente() {
        when(userRepository.findByEmail("inexistente@email.com"))
                .thenReturn(Optional.empty());

        assertThrows(
                BusinessException.class,
                () -> authService.resendVerification("inexistente@email.com")
        );

        verify(emailVerificationService, never())
                .resendVerificationLink(any(User.class));
    }

    @Test
    void deveRealizarLoginComSucesso() {
        User user = criarUsuario("matheus@email.com", true);

        LoginRequest request = new LoginRequest(
                " MATHEUS@EMAIL.COM ",
                "123456"
        );

        when(userRepository.findByEmail("matheus@email.com"))
                .thenReturn(Optional.of(user));
        when(tokenProvider.generateToken(user))
                .thenReturn("jwt-teste");

        AuthResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals("jwt-teste", response.getToken());
        assertEquals("Bearer", response.getTokenType());
        assertEquals(user.getId(), response.getUser().getId());
        assertEquals(user.getName(), response.getUser().getName());
        assertEquals(user.getEmail(), response.getUser().getEmail());

        verify(authenticationManager).authenticate(
                any(UsernamePasswordAuthenticationToken.class)
        );
        verify(tokenProvider).generateToken(user);
    }

    @Test
    void naoDeveRealizarLoginComUsuarioInexistente() {
        LoginRequest request = new LoginRequest(
                "inexistente@email.com",
                "123456"
        );

        when(userRepository.findByEmail("inexistente@email.com"))
                .thenReturn(Optional.empty());

        assertThrows(
                BusinessException.class,
                () -> authService.login(request)
        );

        verify(authenticationManager, never()).authenticate(any());
        verify(tokenProvider, never()).generateToken(any());
    }

    @Test
    void naoDeveRealizarLoginComEmailNaoConfirmado() {
        User user = criarUsuario("matheus@email.com", false);

        LoginRequest request = new LoginRequest(
                "matheus@email.com",
                "123456"
        );

        when(userRepository.findByEmail("matheus@email.com"))
                .thenReturn(Optional.of(user));

        assertThrows(
                BusinessException.class,
                () -> authService.login(request)
        );

        verify(authenticationManager, never()).authenticate(any());
        verify(tokenProvider, never()).generateToken(any());
    }

    @Test
    void devePropagarFalhaDaAutenticacao() {
        User user = criarUsuario("matheus@email.com", true);

        LoginRequest request = new LoginRequest(
                "matheus@email.com",
                "senha-incorreta"
        );

        when(userRepository.findByEmail("matheus@email.com"))
                .thenReturn(Optional.of(user));

        when(authenticationManager.authenticate(
                any(UsernamePasswordAuthenticationToken.class)
        )).thenThrow(new RuntimeException("Falha na autenticação"));

        assertThrows(
                RuntimeException.class,
                () -> authService.login(request)
        );

        verify(tokenProvider, never()).generateToken(any());
    }

    @Test
    void naoDeveRealizarLoginComEmailNaoEncontrado() {
        LoginRequest request = new LoginRequest(
                "desconhecido@email.com",
                "123456"
        );

        when(userRepository.findByEmail("desconhecido@email.com"))
                .thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> authService.login(request)
        );

        assertEquals("E-mail ou senha inválidos.", exception.getMessage());
    }

    @Test
    void naoDeveRealizarLoginGoogleQuandoServidorNaoEstiverConfigurado() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> authService.googleLogin("credencial-teste")
        );

        assertEquals(
                "Login com Google não está configurado no servidor.",
                exception.getMessage()
        );

        verifyNoInteractions(userRepository);
        verifyNoInteractions(tokenProvider);
    }

    @Test
    void naoDeveRealizarLoginGoogleSemCredencial() {
        AuthService configuredAuthService = new AuthService(
                userRepository,
                categoryRepository,
                passwordEncoder,
                tokenProvider,
                authenticationManager,
                emailVerificationService,
                "google-client-id"
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> configuredAuthService.googleLogin(" ")
        );

        assertEquals(
                "Credencial do Google não informada.",
                exception.getMessage()
        );

        verifyNoInteractions(userRepository);
        verifyNoInteractions(tokenProvider);
    }

    @Test
    void deveTratarErroDeSegurancaAoValidarCredencialGoogle() {
        AuthService configuredAuthService = new AuthService(
                userRepository,
                categoryRepository,
                passwordEncoder,
                tokenProvider,
                authenticationManager,
                emailVerificationService,
                "google-client-id"
        );

        try (MockedStatic<GoogleNetHttpTransport> transportMock =
                     mockStatic(GoogleNetHttpTransport.class)) {

            transportMock.when(GoogleNetHttpTransport::newTrustedTransport)
                    .thenThrow(new GeneralSecurityException("Erro de segurança"));

            BusinessException exception = assertThrows(
                    BusinessException.class,
                    () -> configuredAuthService.googleLogin("credencial-teste")
            );

            assertEquals(
                    "Não foi possível validar a credencial do Google.",
                    exception.getMessage()
            );
        }

        verifyNoInteractions(userRepository);
        verifyNoInteractions(tokenProvider);
    }

    @Test
    void naoDeveRealizarLoginGoogleComCredencialInvalidaOuExpirada() {
        AuthService configuredAuthService = new AuthService(
                userRepository,
                categoryRepository,
                passwordEncoder,
                tokenProvider,
                authenticationManager,
                emailVerificationService,
                "google-client-id"
        );

        try (MockedStatic<GoogleNetHttpTransport> transportMock =
                     mockStatic(GoogleNetHttpTransport.class);
             MockedConstruction<GoogleIdTokenVerifier.Builder> builderMock =
                     mockConstruction(
                             GoogleIdTokenVerifier.Builder.class,
                             (builder, context) -> {
                                 GoogleIdTokenVerifier verifier =
                                         mock(GoogleIdTokenVerifier.class);

                                 when(builder.setAudience(anyCollection()))
                                         .thenReturn(builder);

                                 when(builder.build()).thenReturn(verifier);

                                 try {
                                     when(verifier.verify("credencial-invalida"))
                                             .thenReturn(null);
                                 } catch (Exception e) {
                                     throw new RuntimeException(e);
                                 }
                             }
                     )) {

            transportMock.when(GoogleNetHttpTransport::newTrustedTransport)
                          .thenReturn(mock(NetHttpTransport.class));

            BusinessException exception = assertThrows(
                    BusinessException.class,
                    () -> configuredAuthService.googleLogin("credencial-invalida")
            );

            assertEquals(
                    "Credencial do Google inválida ou expirada.",
                    exception.getMessage()
            );

            assertEquals(1, builderMock.constructed().size());
        }

        verifyNoInteractions(userRepository);
        verifyNoInteractions(tokenProvider);
    }
        @Test
void naoDeveRealizarLoginGoogleComEmailNaoVerificado() {
    AuthService configuredAuthService = new AuthService(
            userRepository,
            categoryRepository,
            passwordEncoder,
            tokenProvider,
            authenticationManager,
            emailVerificationService,
            "google-client-id"
    );

    try (MockedStatic<GoogleNetHttpTransport> transportMock =
                 mockStatic(GoogleNetHttpTransport.class);
         MockedConstruction<GoogleIdTokenVerifier.Builder> builderMock =
                 mockConstruction(
                         GoogleIdTokenVerifier.Builder.class,
                         (builder, context) -> {
                             GoogleIdTokenVerifier verifier =
                                     mock(GoogleIdTokenVerifier.class);

                             GoogleIdToken idToken = mock(GoogleIdToken.class);
                             GoogleIdToken.Payload payload =
                                     mock(GoogleIdToken.Payload.class);

                             when(builder.setAudience(anyCollection()))
                                     .thenReturn(builder);

                             when(builder.build()).thenReturn(verifier);
                             when(idToken.getPayload()).thenReturn(payload);
                             when(payload.getEmailVerified()).thenReturn(false);

                             try {
                                 when(verifier.verify("credencial-teste"))
                                         .thenReturn(idToken);
                             } catch (Exception e) {
                                 throw new RuntimeException(e);
                             }
                         }
                 )) {

        transportMock.when(GoogleNetHttpTransport::newTrustedTransport)
                .thenReturn(mock(NetHttpTransport.class));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> configuredAuthService.googleLogin("credencial-teste")
        );

        assertEquals(
                "O Google não confirmou o endereço de e-mail desta conta.",
                exception.getMessage()
        );

        assertEquals(1, builderMock.constructed().size());
    }

    verifyNoInteractions(userRepository);
    verifyNoInteractions(tokenProvider);
}
        @Test
    void deveCriarUsuarioNovoAoRealizarLoginGoogle() {
        AuthService configuredAuthService = new AuthService(
                userRepository,
                categoryRepository,
                passwordEncoder,
                tokenProvider,
                authenticationManager,
                emailVerificationService,
                "google-client-id"
        );

        try (MockedStatic<GoogleNetHttpTransport> transportMock =
                     mockStatic(GoogleNetHttpTransport.class);
             MockedConstruction<GoogleIdTokenVerifier.Builder> builderMock =
                     mockConstruction(
                             GoogleIdTokenVerifier.Builder.class,
                             (builder, context) -> {
                                 GoogleIdTokenVerifier verifier =
                                         mock(GoogleIdTokenVerifier.class);

                                 GoogleIdToken idToken = mock(GoogleIdToken.class);
                                 GoogleIdToken.Payload payload =
                                         mock(GoogleIdToken.Payload.class);

                                 when(builder.setAudience(anyCollection()))
                                         .thenReturn(builder);
                                 when(builder.build()).thenReturn(verifier);

                                 when(idToken.getPayload()).thenReturn(payload);
                                 when(payload.getEmailVerified()).thenReturn(true);
                                 when(payload.getSubject()).thenReturn("google-123");
                                 when(payload.getEmail())
                                         .thenReturn("MATHEUS@EMAIL.COM");
                                 when(payload.get("name"))
                                         .thenReturn("Matheus Google");

                                 try {
                                     when(verifier.verify("credencial-valida"))
                                             .thenReturn(idToken);
                                 } catch (Exception e) {
                                     throw new RuntimeException(e);
                                 }
                             }
                     )) {

            transportMock.when(GoogleNetHttpTransport::newTrustedTransport)
                    .thenReturn(mock(NetHttpTransport.class));

            when(userRepository.findByGoogleId("google-123"))
                    .thenReturn(Optional.empty());

            when(userRepository.findByEmail("matheus@email.com"))
                    .thenReturn(Optional.empty());

            when(passwordEncoder.encode(anyString()))
                    .thenReturn("senha-criptografada");

            when(userRepository.save(any(User.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            when(tokenProvider.generateToken(any(User.class)))
                    .thenReturn("jwt-google-teste");

            AuthResponse response =
                    configuredAuthService.googleLogin("credencial-valida");

            assertNotNull(response);
            assertEquals("jwt-google-teste", response.getToken());
            assertEquals("Bearer", response.getTokenType());
            assertEquals("Matheus Google", response.getUser().getName());
            assertEquals("matheus@email.com", response.getUser().getEmail());

            ArgumentCaptor<User> userCaptor =
                    ArgumentCaptor.forClass(User.class);

            verify(userRepository).save(userCaptor.capture());

            User savedUser = userCaptor.getValue();

            assertEquals("Matheus Google", savedUser.getName());
            assertEquals("matheus@email.com", savedUser.getEmail());
            assertEquals("google-123", savedUser.getGoogleId());
            assertEquals("senha-criptografada", savedUser.getPassword());
            assertEquals(Role.ROLE_USER, savedUser.getRole());
            assertTrue(savedUser.getEmailVerified());

            ArgumentCaptor<List<Category>> categoriesCaptor =
                    ArgumentCaptor.forClass(List.class);

            verify(categoryRepository).saveAll(categoriesCaptor.capture());

            assertEquals(11, categoriesCaptor.getValue().size());

            verify(passwordEncoder).encode(anyString());
            verify(tokenProvider).generateToken(savedUser);
            assertEquals(1, builderMock.constructed().size());
        }
    }
    @Test
    void deveVincularContaExistenteAoRealizarLoginGoogle() {
        AuthService configuredAuthService = new AuthService(
                userRepository,
                categoryRepository,
                passwordEncoder,
                tokenProvider,
                authenticationManager,
                emailVerificationService,
                "google-client-id"
        );

        User existingUser = criarUsuario("matheus@email.com", false);

        try (MockedStatic<GoogleNetHttpTransport> transportMock =
                     mockStatic(GoogleNetHttpTransport.class);
             MockedConstruction<GoogleIdTokenVerifier.Builder> builderMock =
                     mockConstruction(
                             GoogleIdTokenVerifier.Builder.class,
                             (builder, context) -> {
                                 GoogleIdTokenVerifier verifier =
                                         mock(GoogleIdTokenVerifier.class);

                                 GoogleIdToken idToken = mock(GoogleIdToken.class);
                                 GoogleIdToken.Payload payload =
                                         mock(GoogleIdToken.Payload.class);

                                 when(builder.setAudience(anyCollection()))
                                         .thenReturn(builder);
                                 when(builder.build()).thenReturn(verifier);

                                 when(idToken.getPayload()).thenReturn(payload);
                                 when(payload.getEmailVerified()).thenReturn(true);
                                 when(payload.getSubject()).thenReturn("google-456");
                                 when(payload.getEmail())
                                         .thenReturn("MATHEUS@EMAIL.COM");

                                 try {
                                     when(verifier.verify("credencial-vinculo"))
                                             .thenReturn(idToken);
                                 } catch (Exception e) {
                                     throw new RuntimeException(e);
                                 }
                             }
                     )) {

            transportMock.when(GoogleNetHttpTransport::newTrustedTransport)
                    .thenReturn(mock(NetHttpTransport.class));

            when(userRepository.findByGoogleId("google-456"))
                    .thenReturn(Optional.empty());

            when(userRepository.findByEmail("matheus@email.com"))
                    .thenReturn(Optional.of(existingUser));

            when(userRepository.save(existingUser))
                    .thenReturn(existingUser);

            when(tokenProvider.generateToken(existingUser))
                    .thenReturn("jwt-vinculado");

            AuthResponse response =
                    configuredAuthService.googleLogin("credencial-vinculo");

            assertNotNull(response);
            assertEquals("jwt-vinculado", response.getToken());
            assertEquals("Bearer", response.getTokenType());

            assertEquals("google-456", existingUser.getGoogleId());
            assertTrue(existingUser.getEmailVerified());

            verify(userRepository).findByGoogleId("google-456");
            verify(userRepository).findByEmail("matheus@email.com");
            verify(userRepository).save(existingUser);
            verify(categoryRepository, never()).saveAll(anyList());
            verify(tokenProvider).generateToken(existingUser);

            assertEquals(1, builderMock.constructed().size());
        }
    }

    private User criarUsuario(String email, boolean emailVerificado) {
        return User.builder()
                .id(UUID.randomUUID())
                .name("Matheus Gasco")
                .email(email)
                .password("senha-criptografada")
                .role(Role.ROLE_USER)
                .emailVerified(emailVerificado)
                .build();
    }

    @Test
    void naoDeveVincularContaJaAssociadaAOutroGoogle() {
        AuthService configuredAuthService = new AuthService(
                userRepository,
                categoryRepository,
                passwordEncoder,
                tokenProvider,
                authenticationManager,
                emailVerificationService,
                "google-client-id"
        );

        User existingUser = criarUsuario("matheus@email.com", false);
        existingUser.setGoogleId("google-antigo");

        try (MockedStatic<GoogleNetHttpTransport> transportMock =
                     mockStatic(GoogleNetHttpTransport.class);
             MockedConstruction<GoogleIdTokenVerifier.Builder> builderMock =
                     mockConstruction(
                             GoogleIdTokenVerifier.Builder.class,
                             (builder, context) -> {
                                 GoogleIdTokenVerifier verifier =
                                         mock(GoogleIdTokenVerifier.class);

                                 GoogleIdToken idToken = mock(GoogleIdToken.class);
                                 GoogleIdToken.Payload payload =
                                         mock(GoogleIdToken.Payload.class);

                                 when(builder.setAudience(anyCollection()))
                                         .thenReturn(builder);
                                 when(builder.build()).thenReturn(verifier);

                                 when(idToken.getPayload()).thenReturn(payload);
                                 when(payload.getEmailVerified()).thenReturn(true);
                                 when(payload.getSubject()).thenReturn("google-novo");
                                 when(payload.getEmail())
                                         .thenReturn("MATHEUS@EMAIL.COM");

                                 try {
                                     when(verifier.verify("credencial-conflito"))
                                             .thenReturn(idToken);
                                 } catch (Exception e) {
                                     throw new RuntimeException(e);
                                 }
                             }
                     )) {

            transportMock.when(GoogleNetHttpTransport::newTrustedTransport)
                    .thenReturn(mock(NetHttpTransport.class));

            when(userRepository.findByGoogleId("google-novo"))
                    .thenReturn(Optional.empty());

            when(userRepository.findByEmail("matheus@email.com"))
                    .thenReturn(Optional.of(existingUser));

            BusinessException exception = assertThrows(
                    BusinessException.class,
                    () -> configuredAuthService.googleLogin("credencial-conflito")
            );

            assertEquals(
                    "Este e-mail já está vinculado a outra conta Google.",
                    exception.getMessage()
            );

            assertEquals("google-antigo", existingUser.getGoogleId());

            verify(userRepository, never()).save(any(User.class));
            verify(tokenProvider, never()).generateToken(any(User.class));

            assertEquals(1, builderMock.constructed().size());
        }
    }
}