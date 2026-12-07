
package com.gestaofinanceira.modules.consultation;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConsultationRequestTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    void deveAceitarSolicitacaoValida() {
        ConsultationRequest request = new ConsultationRequest(
                "Usuario Teste",
                "teste@email.com",
                "21999999999",
                "Gostaria de conhecer os serviços."
        );

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void naoDeveAceitarNomeVazio() {
        ConsultationRequest request = new ConsultationRequest(
                " ",
                "teste@email.com",
                "21999999999",
                "Mensagem de teste."
        );

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void naoDeveAceitarNomeMaiorQueCemCaracteres() {
        ConsultationRequest request = new ConsultationRequest(
                "A".repeat(101),
                "teste@email.com",
                "21999999999",
                "Mensagem de teste."
        );

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void naoDeveAceitarEmailVazio() {
        ConsultationRequest request = new ConsultationRequest(
                "Usuario Teste",
                " ",
                "21999999999",
                "Mensagem de teste."
        );

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void naoDeveAceitarEmailInvalido() {
        ConsultationRequest request = new ConsultationRequest(
                "Usuario Teste",
                "email-invalido",
                "21999999999",
                "Mensagem de teste."
        );

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void naoDeveAceitarEmailMaiorQueCentoECinquentaCaracteres() {
        ConsultationRequest request = new ConsultationRequest(
                "Usuario Teste",
                "a".repeat(140) + "@email.com",
                "21999999999",
                "Mensagem de teste."
        );

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void naoDeveAceitarTelefoneVazio() {
        ConsultationRequest request = new ConsultationRequest(
                "Usuario Teste",
                "teste@email.com",
                " ",
                "Mensagem de teste."
        );

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void naoDeveAceitarTelefoneMaiorQueTrintaCaracteres() {
        ConsultationRequest request = new ConsultationRequest(
                "Usuario Teste",
                "teste@email.com",
                "1".repeat(31),
                "Mensagem de teste."
        );

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void naoDeveAceitarMensagemVazia() {
        ConsultationRequest request = new ConsultationRequest(
                "Usuario Teste",
                "teste@email.com",
                "21999999999",
                " "
        );

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void naoDeveAceitarMensagemMaiorQueTresMilCaracteres() {
        ConsultationRequest request = new ConsultationRequest(
                "Usuario Teste",
                "teste@email.com",
                "21999999999",
                "A".repeat(3001)
        );

        assertFalse(validator.validate(request).isEmpty());
    }
}
