
package com.gestaofinanceira;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.mockStatic;

class BackendApplicationTest {

    @Test
    void deveIniciarAplicacaoSpringBoot() {
        try (var springApplication = mockStatic(SpringApplication.class)) {

            springApplication.when(() ->
                    SpringApplication.run(BackendApplication.class, new String[0])
            ).thenReturn(null);

            assertDoesNotThrow(() ->
                    BackendApplication.main(new String[0])
            );

            springApplication.verify(() ->
                    SpringApplication.run(BackendApplication.class, new String[0])
            );
        }
    }
}
