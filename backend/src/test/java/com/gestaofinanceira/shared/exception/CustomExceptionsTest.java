package com.gestaofinanceira.shared.exception;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CustomExceptionsTest {

    @Test
    void deveCriarBusinessExceptionComMensagem() {
        BusinessException exception =
                new BusinessException("Operação não permitida");

        assertEquals("Operação não permitida", exception.getMessage());
    }

    @Test
    void deveCriarResourceNotFoundExceptionComMensagem() {
        ResourceNotFoundException exception =
                new ResourceNotFoundException("Recurso não encontrado");

        assertEquals("Recurso não encontrado", exception.getMessage());
    }
}