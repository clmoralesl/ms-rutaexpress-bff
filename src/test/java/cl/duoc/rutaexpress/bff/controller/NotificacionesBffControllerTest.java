package cl.duoc.rutaexpress.bff.controller;

import cl.duoc.rutaexpress.bff.config.JwtRoleConverter;
import cl.duoc.rutaexpress.bff.config.SecurityConfig;
import cl.duoc.rutaexpress.bff.service.BffProxyService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import java.util.stream.Stream;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(NotificacionesBffController.class)
@Import({SecurityConfig.class, JwtRoleConverter.class})
class NotificacionesBffControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BffProxyService proxyService;

    @MockBean
    private JwtDecoder jwtDecoder;

    private static final String CODIGO = "RTX-2026-ABC123";
    private static final String SERVICIO = "ms-rutaexpress-notificaciones";

    private void simularPdf(String ruta) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        when(proxyService.reenviar(any(), eq(ruta), any(), any(), any(), eq(SERVICIO)))
                .thenReturn(ResponseEntity.ok().headers(headers).body("%PDF-1.4 mock".getBytes()));
    }

    static Stream<String> codigosInvalidos() {
        return Stream.of("RTX_2026_ABC", "RTX.2026", "A".repeat(51));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ROLE_CLIENTE", "ROLE_AUDITOR", "ROLE_USER"})
    @DisplayName("GET etiquetas/{codigo}/pdf sin rol de personal retorna 403 y no llama a notificaciones")
    void etiquetaPdfSinRolDePersonalRetorna403(String rol) throws Exception {
        mockMvc.perform(get("/api/bff/notificaciones/etiquetas/{c}/pdf", CODIGO)
                        .with(jwt().authorities(new SimpleGrantedAuthority(rol))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(proxyService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ROLE_CLIENTE", "ROLE_AUDITOR", "ROLE_USER"})
    @DisplayName("GET etiquetas/{codigo}/estado sin rol de personal retorna 403 y no llama a notificaciones")
    void etiquetaEstadoSinRolDePersonalRetorna403(String rol) throws Exception {
        mockMvc.perform(get("/api/bff/notificaciones/etiquetas/{c}/estado", CODIGO)
                        .with(jwt().authorities(new SimpleGrantedAuthority(rol))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(proxyService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ROLE_ADMIN", "ROLE_DESPACHADOR", "ROLE_OPERADOR"})
    @DisplayName("GET etiquetas/{codigo}/pdf con rol de personal retorna 200 y PDF")
    void etiquetaPdfPersonalRetorna200(String rol) throws Exception {
        simularPdf("/api/notificaciones/etiquetas/" + CODIGO + "/pdf");
        mockMvc.perform(get("/api/bff/notificaciones/etiquetas/{c}/pdf", CODIGO)
                        .with(jwt().authorities(new SimpleGrantedAuthority(rol))))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ROLE_ADMIN", "ROLE_DESPACHADOR", "ROLE_OPERADOR"})
    @DisplayName("GET etiquetas/{codigo}/estado con rol de personal retorna 200")
    void etiquetaEstadoPersonalRetorna200(String rol) throws Exception {
        when(proxyService.reenviar(any(), eq("/api/notificaciones/etiquetas/" + CODIGO + "/estado"),
                any(), any(), any(), eq(SERVICIO)))
                .thenReturn(ResponseEntity.ok().body("{\"disponible\":true}"));
        mockMvc.perform(get("/api/bff/notificaciones/etiquetas/{c}/estado", CODIGO)
                        .with(jwt().authorities(new SimpleGrantedAuthority(rol))))
                .andExpect(status().isOk());
    }

    @ParameterizedTest
    @MethodSource("codigosInvalidos")
    @DisplayName("Codigo fuera del patron en pdf y estado retorna 400 sin llamar a notificaciones")
    void etiquetaCodigoInvalidoRetorna400(String codigo) throws Exception {
        for (String sufijo : new String[] {"pdf", "estado"}) {
            mockMvc.perform(get("/api/bff/notificaciones/etiquetas/{c}/" + sufijo, codigo)
                            .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_OPERADOR"))))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(proxyService);
    }

    @Test
    @DisplayName("Codigo de 50 caracteres (limite del patron) se reenvia a notificaciones")
    void etiquetaCodigoDeCincuentaCaracteresSeReenvia() throws Exception {
        String codigo = "A".repeat(50);
        simularPdf("/api/notificaciones/etiquetas/" + codigo + "/pdf");
        mockMvc.perform(get("/api/bff/notificaciones/etiquetas/{c}/pdf", codigo)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_OPERADOR"))))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("POST etiquetas/generar con ROLE_DESPACHADOR se reenvia (alineado con puedeSolicitarEtiqueta)")
    void generarEtiquetaDespachadorRetornaOk() throws Exception {
        when(proxyService.reenviar(any(), eq("/api/notificaciones/etiquetas/generar"), any(), any(), any(), eq(SERVICIO)))
                .thenReturn(ResponseEntity.ok().body("OK".getBytes()));
        mockMvc.perform(post("/api/bff/notificaciones/etiquetas/generar")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_DESPACHADOR")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigoSeguimiento\":\"RTX-2026-ABC123\"}"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("POST etiquetas/generar con ROLE_AUDITOR retorna 403 sin llamar a notificaciones")
    void generarEtiquetaAuditorRetorna403() throws Exception {
        mockMvc.perform(post("/api/bff/notificaciones/etiquetas/generar")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_AUDITOR")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigoSeguimiento\":\"RTX-2026-ABC123\"}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(proxyService);
    }

    @Test
    @DisplayName("Ruta no declarada bajo /api/bff/notificaciones queda denegada por defecto")
    void rutaNoDeclaradaDeNotificacionesRetorna403() throws Exception {
        mockMvc.perform(get("/api/bff/notificaciones/estadisticas")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET etiquetas/{codigo}/estado sin token retorna 401")
    void etiquetaEstadoSinTokenRetorna401() throws Exception {
        mockMvc.perform(get("/api/bff/notificaciones/etiquetas/{c}/estado", CODIGO))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /api/bff/notificaciones/etiquetas/{codigo}/pdf sin autenticacion retorna 401 Unauthorized")
    void obtenerPdfSinTokenRetorna401() throws Exception {
        mockMvc.perform(get("/api/bff/notificaciones/etiquetas/RT-TEST-01/pdf"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("POST /api/bff/notificaciones/etiquetas/generar con ROLE_OPERADOR retorna 200 OK")
    void generarEtiquetaOperadorRetornaOk() throws Exception {
        byte[] cuerpo = "{\"codigoSeguimiento\":\"RT-TEST-02\"}".getBytes();
        when(proxyService.reenviar(any(), eq("/api/notificaciones/etiquetas/generar"), any(), any(), any(), eq("ms-rutaexpress-notificaciones")))
                .thenReturn(ResponseEntity.ok().body("OK".getBytes()));

        mockMvc.perform(post("/api/bff/notificaciones/etiquetas/generar")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_OPERADOR")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("POST /api/bff/notificaciones/etiquetas/generar con ROLE_CLIENTE retorna 403 Forbidden")
    void generarEtiquetaClienteRetorna403() throws Exception {
        byte[] cuerpo = "{\"codigoSeguimiento\":\"RT-TEST-02\"}".getBytes();

        mockMvc.perform(post("/api/bff/notificaciones/etiquetas/generar")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENTE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/bff/notificaciones/tickets-picking/{codigo}/pdf sin autenticacion retorna 401")
    void ticketPickingPdfSinAutenticacionRetorna401() throws Exception {
        mockMvc.perform(get("/api/bff/notificaciones/tickets-picking/RTX-12345/pdf"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /api/bff/notificaciones/tickets-picking/{codigo}/pdf con ROLE_CLIENTE retorna 403 Forbidden")
    void ticketPickingPdfClienteRetorna403() throws Exception {
        mockMvc.perform(get("/api/bff/notificaciones/tickets-picking/RTX-12345/pdf")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENTE"))))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/bff/notificaciones/tickets-picking/{codigo}/pdf con ROLE_OPERADOR retorna 200 OK y PDF")
    void ticketPickingPdfOperadorRetornaOk() throws Exception {
        byte[] pdfMock = "%PDF-1.4 ticket mock".getBytes();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);

        when(proxyService.reenviar(any(), eq("/api/notificaciones/tickets-picking/RTX-12345/pdf"), any(), any(), any(), eq("ms-rutaexpress-notificaciones")))
                .thenReturn(ResponseEntity.ok().headers(headers).body(pdfMock));

        mockMvc.perform(get("/api/bff/notificaciones/tickets-picking/RTX-12345/pdf")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_OPERADOR"))))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));
    }

    @Test
    @DisplayName("GET /api/bff/notificaciones/tickets-picking/{codigo}/pdf con codigo invalido retorna 400 Bad Request")
    void ticketPickingPdfCodigoInvalidoRetorna400() throws Exception {
        mockMvc.perform(get("/api/bff/notificaciones/tickets-picking/codigo!invalido$/pdf")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_OPERADOR"))))
                .andExpect(status().isBadRequest());
    }
}
