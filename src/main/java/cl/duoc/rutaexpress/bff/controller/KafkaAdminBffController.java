package cl.duoc.rutaexpress.bff.controller;

import cl.duoc.rutaexpress.bff.service.BffProxyService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/bff/mensajeria/kafka")
@PreAuthorize("hasRole('ADMIN')")
public class KafkaAdminBffController {

    private static final String PATRON_NOMBRE = "^[a-zA-Z0-9._-]{1,249}$";
    private static final String NOMBRE_SERVICIO = "ms-rutaexpress-mensajeria-kafka";

    private final String mensajeriaKafkaUrl;
    private final String secretoInterno;
    private final BffProxyService proxyService;

    public KafkaAdminBffController(
            @Value("${rutaexpress.mensajeria-kafka.url}") String mensajeriaKafkaUrl,
            @Value("${rutaexpress.secreto-interno:}") String secretoInterno,
            BffProxyService proxyService) {
        this.mensajeriaKafkaUrl = mensajeriaKafkaUrl;
        this.secretoInterno = secretoInterno;
        this.proxyService = proxyService;
    }

    private ResponseEntity<?> reenviarConAutenticacionInterna(
            String rutaDestino,
            HttpServletRequest request,
            JwtAuthenticationToken authentication,
            byte[] body) {
        HttpHeaders headers = new HttpHeaders();
        if (secretoInterno != null && !secretoInterno.isBlank()) {
            headers.set("X-Servicio-Interno", secretoInterno.trim());
        }
        return proxyService.reenviar(
                mensajeriaKafkaUrl,
                rutaDestino,
                request,
                authentication,
                body,
                NOMBRE_SERVICIO,
                headers
        );
    }

    private boolean esNombreValido(String nombre) {
        return nombre != null
                && !nombre.equals(".")
                && !nombre.equals("..")
                && nombre.matches(PATRON_NOMBRE);
    }

    private ResponseEntity<byte[]> respuestaNombreInvalido() {
        return ResponseEntity.badRequest()
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"mensaje\":\"Nombre de topico invalido\"}".getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/topicos")
    public ResponseEntity<?> listarTopicos(HttpServletRequest request, JwtAuthenticationToken authentication) {
        return reenviarConAutenticacionInterna("/api/mensajeria/kafka/topicos", request, authentication, null);
    }

    @GetMapping("/topicos/{nombre}")
    public ResponseEntity<?> obtenerTopico(
            @PathVariable String nombre,
            HttpServletRequest request,
            JwtAuthenticationToken authentication) {
        if (!esNombreValido(nombre)) {
            return respuestaNombreInvalido();
        }
        return reenviarConAutenticacionInterna("/api/mensajeria/kafka/topicos/" + nombre, request, authentication, null);
    }

    @PostMapping("/topicos")
    public ResponseEntity<?> crearTopico(
            @RequestBody(required = false) byte[] body,
            HttpServletRequest request,
            JwtAuthenticationToken authentication) {
        return reenviarConAutenticacionInterna("/api/mensajeria/kafka/topicos", request, authentication, body);
    }

    @PutMapping("/topicos/{nombre}/configuracion")
    public ResponseEntity<?> modificarConfiguracion(
            @PathVariable String nombre,
            @RequestBody(required = false) byte[] body,
            HttpServletRequest request,
            JwtAuthenticationToken authentication) {
        if (!esNombreValido(nombre)) {
            return respuestaNombreInvalido();
        }
        return reenviarConAutenticacionInterna(
                "/api/mensajeria/kafka/topicos/" + nombre + "/configuracion",
                request,
                authentication,
                body
        );
    }

    @PostMapping("/topicos/{nombre}/particiones")
    public ResponseEntity<?> aumentarParticiones(
            @PathVariable String nombre,
            @RequestBody(required = false) byte[] body,
            HttpServletRequest request,
            JwtAuthenticationToken authentication) {
        if (!esNombreValido(nombre)) {
            return respuestaNombreInvalido();
        }
        return reenviarConAutenticacionInterna(
                "/api/mensajeria/kafka/topicos/" + nombre + "/particiones",
                request,
                authentication,
                body
        );
    }

    @DeleteMapping("/topicos/{nombre}")
    public ResponseEntity<?> eliminarTopico(
            @PathVariable String nombre,
            HttpServletRequest request,
            JwtAuthenticationToken authentication) {
        if (!esNombreValido(nombre)) {
            return respuestaNombreInvalido();
        }
        return reenviarConAutenticacionInterna("/api/mensajeria/kafka/topicos/" + nombre, request, authentication, null);
    }

    @GetMapping("/brokers")
    public ResponseEntity<?> listarBrokers(HttpServletRequest request, JwtAuthenticationToken authentication) {
        return reenviarConAutenticacionInterna("/api/mensajeria/kafka/brokers", request, authentication, null);
    }

    @GetMapping("/grupos")
    public ResponseEntity<?> listarGrupos(HttpServletRequest request, JwtAuthenticationToken authentication) {
        return reenviarConAutenticacionInterna("/api/mensajeria/kafka/grupos", request, authentication, null);
    }
}
