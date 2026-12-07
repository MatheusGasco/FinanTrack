package com.gestaofinanceira.modules.auth;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AuthRequestValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validator = Validation.buildDefaultValidatorFactory()
                .getValidator();
    }

    @Test
    void deveAceitarLoginValido() {
        LoginRequest request =
                new LoginRequest("usuario@email.com", "123456");

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void naoDeveAceitarLoginSemEmail() {
        LoginRequest request = new LoginRequest("", "123456");

        assertTrue(validator.validate(request).stream()
                .anyMatch(error -> error.getPropertyPath().toString().equals("email")));
    }

    @Test
    void naoDeveAceitarLoginComEmailInvalido() {
        LoginRequest request = new LoginRequest("email-invalido", "123456");

        assertTrue(validator.validate(request).stream()
                .anyMatch(error -> error.getPropertyPath().toString().equals("email")));
    }

    @Test
    void naoDeveAceitarLoginSemSenha() {
        LoginRequest request =
                new LoginRequest("usuario@email.com", " ");

        assertTrue(validator.validate(request).stream()
                .anyMatch(error -> error.getPropertyPath().toString().equals("password")));
    }

    @Test
    void deveAceitarCadastroValido() {
        RegisterRequest request = new RegisterRequest(
                "Usuário Teste",
                "usuario@email.com",
                "123456"
        );

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void naoDeveAceitarCadastroSemNome() {
        RegisterRequest request = new RegisterRequest(
                "", "usuario@email.com", "123456");

        assertTrue(validator.validate(request).stream()
                .anyMatch(error -> error.getPropertyPath().toString().equals("name")));
    }

    @Test
    void naoDeveAceitarCadastroComNomeMuitoCurto() {
        RegisterRequest request = new RegisterRequest(
                "A", "usuario@email.com", "123456");

        assertTrue(validator.validate(request).stream()
                .anyMatch(error -> error.getPropertyPath().toString().equals("name")));
    }

    @Test
    void naoDeveAceitarCadastroComNomeMuitoLongo() {
        RegisterRequest request = new RegisterRequest(
                "A".repeat(121), "usuario@email.com", "123456");

        assertTrue(validator.validate(request).stream()
                .anyMatch(error -> error.getPropertyPath().toString().equals("name")));
    }

    @Test
    void naoDeveAceitarCadastroComEmailInvalido() {
        RegisterRequest request = new RegisterRequest(
                "Usuário", "email-invalido", "123456");

        assertTrue(validator.validate(request).stream()
                .anyMatch(error -> error.getPropertyPath().toString().equals("email")));
    }

    @Test
    void naoDeveAceitarCadastroSemSenha() {
        RegisterRequest request = new RegisterRequest(
                "Usuário", "usuario@email.com", "");

        assertTrue(validator.validate(request).stream()
                .anyMatch(error -> error.getPropertyPath().toString().equals("password")));
    }

    @Test
    void naoDeveAceitarCadastroComSenhaCurta() {
        RegisterRequest request = new RegisterRequest(
                "Usuário", "usuario@email.com", "12345");

        assertTrue(validator.validate(request).stream()
                .anyMatch(error -> error.getPropertyPath().toString().equals("password")));
    }
}