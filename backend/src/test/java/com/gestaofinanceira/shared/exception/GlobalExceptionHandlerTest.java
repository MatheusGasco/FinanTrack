package com.gestaofinanceira.shared.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
    }

    @Test
    void deveTratarBusinessException() {
        ResponseEntity<Map<String, Object>> response =
                handler.handleBusinessException(
                        new BusinessException("Saldo insuficiente"));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(400, response.getBody().get("status"));
        assertEquals("Regra de Negócio", response.getBody().get("error"));
        assertEquals("Saldo insuficiente", response.getBody().get("message"));
        assertNotNull(response.getBody().get("timestamp"));
    }

    @Test
    void deveTratarResourceNotFoundException() {
        ResponseEntity<Map<String, Object>> response =
                handler.handleNotFoundException(
                        new ResourceNotFoundException("Conta não encontrada"));

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals(404, response.getBody().get("status"));
        assertEquals("Não Encontrado", response.getBody().get("error"));
        assertEquals("Conta não encontrada", response.getBody().get("message"));
        assertNotNull(response.getBody().get("timestamp"));
    }

    @Test
    void deveTratarErroDeValidacao() {
        BeanPropertyBindingResult bindingResult =
                new BeanPropertyBindingResult(new Object(), "request");

        bindingResult.addError(
                new FieldError("request", "email", "E-mail inválido"));

        bindingResult.addError(
                new FieldError("request", "nome", "Nome obrigatório"));

        MethodArgumentNotValidException exception =
                new MethodArgumentNotValidException(null, bindingResult);

        ResponseEntity<Map<String, Object>> response =
                handler.handleValidationException(exception);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(400, response.getBody().get("status"));
        assertEquals("Dados Inválidos", response.getBody().get("error"));
        assertEquals(
                "Erro de validação nos campos informados",
                response.getBody().get("message"));

        @SuppressWarnings("unchecked")
        Map<String, String> errors =
                (Map<String, String>) response.getBody().get("fieldErrors");

        assertEquals(2, errors.size());
        assertEquals("E-mail inválido", errors.get("email"));
        assertEquals("Nome obrigatório", errors.get("nome"));
        assertNotNull(response.getBody().get("timestamp"));
    }

    @Test
    void deveTratarErroDeMetodoHttpNaoPermitido() {
        HttpRequestMethodNotSupportedException exception =
                new HttpRequestMethodNotSupportedException("PATCH");

        ResponseEntity<Map<String, Object>> response =
                handler.handleMethodNotSupported(exception);

        assertEquals(HttpStatus.METHOD_NOT_ALLOWED, response.getStatusCode());
        assertEquals(405, response.getBody().get("status"));
        assertEquals("Método Não Permitido", response.getBody().get("error"));
        assertEquals(
                "O método HTTP utilizado não é permitido para este endereço.",
                response.getBody().get("message"));
        assertNotNull(response.getBody().get("timestamp"));
    }

    @Test
    void deveTratarErroInternoGenerico() {
        ResponseEntity<Map<String, Object>> response =
                handler.handleGenericException(
                        new RuntimeException("Erro inesperado"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals(500, response.getBody().get("status"));
        assertEquals("Erro Interno do Servidor", response.getBody().get("error"));
        assertEquals(
                "Ocorreu um erro interno. Tente novamente mais tarde.",
                response.getBody().get("message"));
        assertNotNull(response.getBody().get("timestamp"));
    }
}