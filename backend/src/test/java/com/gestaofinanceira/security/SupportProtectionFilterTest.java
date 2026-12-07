
package com.gestaofinanceira.security;

import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.github.stefanbirkner.systemlambda.SystemLambda.withEnvironmentVariable;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SupportProtectionFilterTest {

    private SupportProtectionFilter filter;

    @BeforeEach
    void setUp() {
    filter = new SupportProtectionFilter();

    @SuppressWarnings("unchecked")
    Map<String, ArrayDeque<Long>> requests =
            (Map<String, ArrayDeque<Long>>) ReflectionTestUtils.getField(
                    SupportProtectionFilter.class,
                    "REQUESTS"
            );

    requests.clear();
}

    @Test
    void devePermitirRequisicaoDentroDoLimite() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod("POST");
        request.setRequestURI("/api/support");
        request.setRemoteAddr("192.168.1.10");
        request.setContent("Mensagem de teste".getBytes());

        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, (wrappedRequest, wrappedResponse) -> {
            assertEquals(200, ((MockHttpServletResponse) wrappedResponse).getStatus());
            assertEquals(
                    "Mensagem de teste",
                    new String(wrappedRequest.getInputStream().readAllBytes())
            );
        });

        assertEquals(200, response.getStatus());
    }

    @Test
    void deveBloquearQuartaRequisicaoDoMesmoIp() throws Exception {
        for (int i = 0; i < 3; i++) {
            MockHttpServletRequest request = new MockHttpServletRequest();
            request.setMethod("POST");
            request.setRequestURI("/api/support");
            request.setRemoteAddr("192.168.1.20");

            MockHttpServletResponse response = new MockHttpServletResponse();

            filter.doFilterInternal(request, response, (req, res) -> {});

            assertEquals(200, response.getStatus());
        }

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod("POST");
        request.setRequestURI("/api/support");
        request.setRemoteAddr("192.168.1.20");

        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, (req, res) -> {
            fail("A quarta requisição não deveria chegar à cadeia de filtros.");
        });

        assertEquals(429, response.getStatus());
        assertTrue(response.getContentAsString().contains(
                "Limite de solicitações atingido"
        ));
    }

    @Test
    void deveBloquearCorpoMaiorQueOitoKb() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod("POST");
        request.setRequestURI("/api/support");
        request.setRemoteAddr("192.168.1.30");
        request.setContent(new byte[8193]);

        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, (req, res) -> {
            fail("Uma requisição com corpo muito grande não deveria prosseguir.");
        });

        assertEquals(413, response.getStatus());
        assertTrue(response.getContentAsString().contains(
                "Corpo da requisição excede o limite permitido"
        ));
    }

    @Test
    void deveIdentificarRequisicoesQueNaoPrecisamDoFiltro() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod("GET");
        request.setRequestURI("/api/support");

        assertTrue(filter.shouldNotFilter(request));

        request.setMethod("POST");
        request.setRequestURI("/api/consultations");

        assertTrue(filter.shouldNotFilter(request));

        request.setMethod("POST");
        request.setRequestURI("/api/support");

        assertFalse(filter.shouldNotFilter(request));
    }

    @Test
    void devePermitirRequisicoesDeIpsDiferentes() throws Exception {
        for (int i = 1; i <= 4; i++) {
            MockHttpServletRequest request = new MockHttpServletRequest();
            request.setMethod("POST");
            request.setRequestURI("/api/support");
            request.setRemoteAddr("192.168.1." + i);

            MockHttpServletResponse response = new MockHttpServletResponse();

            filter.doFilterInternal(request, response, (req, res) -> {});

            assertEquals(200, response.getStatus());
        }
    }

    @Test
    void deveBloquearQuandoContentLengthExcedeLimite() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest() {
            @Override
            public long getContentLengthLong() {
                return 9000;
            }
        };

        request.setMethod("POST");
        request.setRequestURI("/api/support");
        request.setRemoteAddr("192.168.1.40");
        request.setContent(new byte[10]);

        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, (req, res) -> {
            fail("A requisição não deveria prosseguir.");
        });

        assertEquals(413, response.getStatus());
    }

    @Test
    void deveBloquearCorpoMaiorQueLimiteMesmoSemContentLengthExcedido() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest() {
            @Override
            public long getContentLengthLong() {
                return 100;
            }
        };

        request.setMethod("POST");
        request.setRequestURI("/api/support");
        request.setRemoteAddr("192.168.1.41");
        request.setContent(new byte[8193]);

        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, (req, res) -> {
            fail("A requisição não deveria prosseguir.");
        });

        assertEquals(413, response.getStatus());
    }

    @Test
    void devePermitirLeituraDoReaderEVerificarTamanhoDoCorpoEmCache() throws Exception {
        String mensagem = "Conteúdo armazenado em cache";

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod("POST");
        request.setRequestURI("/api/support");
        request.setRemoteAddr("192.168.1.50");
        request.setContent(mensagem.getBytes(StandardCharsets.UTF_8));

        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, (wrappedRequest, wrappedResponse) -> {
            assertEquals(mensagem, wrappedRequest.getReader().lines()
                    .reduce("", (a, b) -> a + b));

            int tamanhoEmBytes = mensagem.getBytes(StandardCharsets.UTF_8).length;

            assertEquals(tamanhoEmBytes, wrappedRequest.getContentLength());
            assertEquals(tamanhoEmBytes, wrappedRequest.getContentLengthLong());

            assertEquals(200, response.getStatus());
        });

        assertEquals(200, response.getStatus());
    }

    @Test
    void devePermitirLeituraDoInputStreamEmCache() throws Exception {
        String mensagem = "Teste do fluxo de leitura";

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod("POST");
        request.setRequestURI("/api/support");
        request.setRemoteAddr("192.168.1.60");
        request.setContent(mensagem.getBytes(StandardCharsets.UTF_8));

        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, (wrappedRequest, wrappedResponse) -> {
            ServletInputStream inputStream = wrappedRequest.getInputStream();

            assertTrue(inputStream.isReady());
            assertFalse(inputStream.isFinished());

            assertEquals(
                    mensagem,
                    new String(inputStream.readAllBytes(), StandardCharsets.UTF_8)
            );

            assertTrue(inputStream.isFinished());
        });

        assertEquals(200, response.getStatus());
    }

    @Test
    void deveExecutarReadListenerDoInputStreamEmCache() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod("POST");
        request.setRequestURI("/api/support");
        request.setRemoteAddr("192.168.1.70");
        request.setContent("Teste listener".getBytes(StandardCharsets.UTF_8));

        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, (wrappedRequest, wrappedResponse) -> {
            ServletInputStream inputStream = wrappedRequest.getInputStream();

            ReadListener listener = mock(ReadListener.class);

            doAnswer(invocation -> {
                while (!inputStream.isFinished()) {
                    inputStream.read();
                }
                return null;
            }).when(listener).onDataAvailable();

            inputStream.setReadListener(listener);

            verify(listener).onDataAvailable();
            verify(listener).onAllDataRead();
            verify(listener, never()).onError(any(IOException.class));
        });

        assertEquals(200, response.getStatus());
    }

    @Test
    void deveTratarCorpoVazioNoInputStreamEmCache() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod("POST");
        request.setRequestURI("/api/support");
        request.setRemoteAddr("192.168.1.80");
        request.setContent(new byte[0]);

        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, (wrappedRequest, wrappedResponse) -> {
            ServletInputStream inputStream = wrappedRequest.getInputStream();

            assertTrue(inputStream.isFinished());
            assertTrue(inputStream.isReady());
            assertEquals(-1, inputStream.read());
        });

        assertEquals(200, response.getStatus());
    }

    @Test
    void deveUsarUtf8QuandoCodificacaoNaoForInformada() throws Exception {
        String mensagem = "Olá, teste";

        MockHttpServletRequest request = new MockHttpServletRequest() {
            @Override
            public String getCharacterEncoding() {
                return null;
            }
        };

        request.setMethod("POST");
        request.setRequestURI("/api/support");
        request.setRemoteAddr("192.168.1.90");
        request.setContent(mensagem.getBytes(StandardCharsets.UTF_8));

        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, (wrappedRequest, wrappedResponse) -> {
            BufferedReader reader = wrappedRequest.getReader();

            assertEquals(mensagem, reader.readLine());
        });

        assertEquals(200, response.getStatus());
    }

    @Test
    void deveRemoverRegistrosDeIpsExpirados() throws Exception {
        @SuppressWarnings("unchecked")
        Map<String, ArrayDeque<Long>> requests =
                (Map<String, ArrayDeque<Long>>) ReflectionTestUtils.getField(
                        SupportProtectionFilter.class,
                        "REQUESTS"
                );

        ArrayDeque<Long> expirados = new ArrayDeque<>();
        expirados.add(0L);
        requests.put("192.168.1.100", expirados);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod("POST");
        request.setRequestURI("/api/support");
        request.setRemoteAddr("192.168.1.101");

        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, (req, res) -> {});

        assertEquals(200, response.getStatus());
        assertFalse(requests.containsKey("192.168.1.100"));
    }

    @Test
    void deveBloquearQuandoLimiteDeIpsRastreadosForAtingido() throws Exception {
        @SuppressWarnings("unchecked")
        Map<String, ArrayDeque<Long>> requests =
                (Map<String, ArrayDeque<Long>>) ReflectionTestUtils.getField(
                        SupportProtectionFilter.class,
                        "REQUESTS"
                );

        for (int i = 0; i < 10000; i++) {
            ArrayDeque<Long> timestamps = new ArrayDeque<>();
            timestamps.add(Long.MAX_VALUE);
            requests.put("ip-" + i, timestamps);
        }

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod("POST");
        request.setRequestURI("/api/support");
        request.setRemoteAddr("192.168.1.200");

        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, (req, res) -> {
            fail("A requisição não deveria prosseguir.");
        });

        assertEquals(429, response.getStatus());
        assertTrue(response.getContentAsString().contains(
                "Limite de solicitações atingido"
        ));
    }

    @Test
    void deveExecutarReadListenerComCorpoVazio() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod("POST");
        request.setRequestURI("/api/support");
        request.setRemoteAddr("192.168.1.201");
        request.setContent(new byte[0]);

        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, (wrappedRequest, wrappedResponse) -> {
            ServletInputStream inputStream = wrappedRequest.getInputStream();
            ReadListener listener = mock(ReadListener.class);

            inputStream.setReadListener(listener);

            verify(listener).onAllDataRead();
            verify(listener, never()).onDataAvailable();
            verify(listener, never()).onError(any(IOException.class));
        });

        assertEquals(200, response.getStatus());
    }

    @Test
    void deveNotificarErroQuandoReadListenerLancarExcecao() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod("POST");
        request.setRequestURI("/api/support");
        request.setRemoteAddr("192.168.1.202");
        request.setContent("Teste".getBytes(StandardCharsets.UTF_8));

        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, (wrappedRequest, wrappedResponse) -> {
            ServletInputStream inputStream = wrappedRequest.getInputStream();
            ReadListener listener = mock(ReadListener.class);

            doThrow(new IOException("Falha de leitura"))
                    .when(listener).onDataAvailable();

            inputStream.setReadListener(listener);

            verify(listener).onDataAvailable();
            verify(listener).onError(any(IOException.class));
            verify(listener, never()).onAllDataRead();
        });

        assertEquals(200, response.getStatus());
    }

    @Test
    void deveUsarIpDoCloudflareQuandoVariavelRenderEstiverConfigurada() throws Exception {
        withEnvironmentVariable("RENDER_EXTERNAL_URL", "https://exemplo.onrender.com")
                .execute(() -> {
                    MockHttpServletRequest request = new MockHttpServletRequest();
                    request.setMethod("POST");
                    request.setRequestURI("/api/support");
                    request.setRemoteAddr("192.168.1.10");
                    request.addHeader("CF-Connecting-IP", "203.0.113.25");

                    MockHttpServletResponse response = new MockHttpServletResponse();

                    filter.doFilterInternal(request, response, (req, res) -> {});

                    assertEquals(200, response.getStatus());

                    Map<?, ?> requests = (Map<?, ?>) ReflectionTestUtils.getField(
                            SupportProtectionFilter.class,
                            "REQUESTS"
                    );

                    assertTrue(requests.containsKey("203.0.113.25"));
                });
    }
}
