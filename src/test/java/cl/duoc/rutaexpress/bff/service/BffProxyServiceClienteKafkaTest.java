package cl.duoc.rutaexpress.bff.service;

import cl.duoc.rutaexpress.bff.config.RestTemplateConfig;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class BffProxyServiceClienteKafkaTest {

    @Test
    void soloKafkaUsaElClienteDeTimeoutLargo() {
        RestTemplate general = mock(RestTemplate.class);
        RestTemplate kafka = mock(RestTemplate.class);
        for (RestTemplate cliente : List.of(general, kafka)) {
            when(cliente.exchange(any(URI.class), any(HttpMethod.class), any(HttpEntity.class), eq(byte[].class)))
                    .thenReturn(ResponseEntity.ok(new byte[0]));
        }
        BffProxyService servicio = new BffProxyService(general, kafka);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/bff/x");

        servicio.reenviar("http://k:8089", "/a", request, null, null, "ms-rutaexpress-mensajeria-kafka");
        verify(kafka).exchange(any(URI.class), any(HttpMethod.class), any(HttpEntity.class), eq(byte[].class));
        verifyNoInteractions(general);

        servicio.reenviar("http://m:8087", "/a", request, null, null, "ms-rutaexpress-mensajeria");
        verify(general).exchange(any(URI.class), any(HttpMethod.class), any(HttpEntity.class), eq(byte[].class));
    }

    @Test
    void elContextoInyectaElBeanDeKafka() {
        try (var ctx = new AnnotationConfigApplicationContext(RestTemplateConfig.class, BffProxyService.class)) {
            assertSame(ctx.getBean("restTemplateMensajeriaKafka"),
                    ReflectionTestUtils.getField(ctx.getBean(BffProxyService.class), "restTemplateMensajeriaKafka"));
        }
    }
}
