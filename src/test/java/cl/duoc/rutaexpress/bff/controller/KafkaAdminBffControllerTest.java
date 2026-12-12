package cl.duoc.rutaexpress.bff.controller;

import cl.duoc.rutaexpress.bff.config.JwtRoleConverter;
import cl.duoc.rutaexpress.bff.config.SecurityConfig;
import cl.duoc.rutaexpress.bff.service.BffProxyService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(KafkaAdminBffController.class)
@Import({SecurityConfig.class, JwtRoleConverter.class})
class KafkaAdminBffControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BffProxyService proxyService;

    @MockBean
    private JwtDecoder jwtDecoder;

    @Test
    void adminListaTopicosVerificandoDestinoYRuta() throws Exception {
        when(proxyService.reenviar(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(ResponseEntity.ok("[]".getBytes()));

        mockMvc.perform(get("/api/bff/mensajeria/kafka/topicos")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk());

        ArgumentCaptor<String> rutaCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> servicioCaptor = ArgumentCaptor.forClass(String.class);
        verify(proxyService).reenviar(
                any(),
                rutaCaptor.capture(),
                any(),
                any(),
                any(),
                servicioCaptor.capture(),
                any()
        );
        assertEquals("/api/mensajeria/kafka/topicos", rutaCaptor.getValue());
        assertEquals("ms-rutaexpress-mensajeria-kafka", servicioCaptor.getValue());
    }

    @Test
    void clienteYDespachadorReciben403EnGetPutDelete() throws Exception {
        for (String rol : new String[]{"ROLE_CLIENTE", "ROLE_DESPACHADOR"}) {
            mockMvc.perform(get("/api/bff/mensajeria/kafka/topicos")
                            .with(jwt().authorities(new SimpleGrantedAuthority(rol))))
                    .andExpect(status().isForbidden());
            mockMvc.perform(put("/api/bff/mensajeria/kafka/topicos/demo/configuracion")
                            .with(jwt().authorities(new SimpleGrantedAuthority(rol)))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"configuraciones\":{\"retention.ms\":\"60000\"}}"))
                    .andExpect(status().isForbidden());
            mockMvc.perform(delete("/api/bff/mensajeria/kafka/topicos/demo")
                            .with(jwt().authorities(new SimpleGrantedAuthority(rol))))
                    .andExpect(status().isForbidden());
        }
        verifyNoInteractions(proxyService);
    }

    @Test
    void sinTokenRetorna401() throws Exception {
        mockMvc.perform(get("/api/bff/mensajeria/kafka/topicos"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(proxyService);
    }

    @Test
    void nombreInvalidoRetorna400SinReenvio() throws Exception {
        mockMvc.perform(get("/api/bff/mensajeria/kafka/topicos/{nombre}", "a b")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(proxyService);
    }
}
