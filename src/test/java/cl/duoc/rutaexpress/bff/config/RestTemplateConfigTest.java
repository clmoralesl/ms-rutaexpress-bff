package cl.duoc.rutaexpress.bff.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.env.PropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RestTemplateConfigTest {

    private final ApplicationContextRunner contexto =
            new ApplicationContextRunner().withUserConfiguration(RestTemplateConfig.class);

    private static Duration tiempoLectura(RestTemplate restTemplate) {
        return (Duration) ReflectionTestUtils.getField(restTemplate.getRequestFactory(), "readTimeout");
    }

    @Test
    void yamlFijaQuinceSegundosParaEnvios() throws IOException {
        StandardEnvironment entorno = new StandardEnvironment();
        entorno.getPropertySources().remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
        for (PropertySource<?> fuente : new YamlPropertySourceLoader()
                .load("application", new ClassPathResource("application.yml"))) {
            entorno.getPropertySources().addLast(fuente);
        }
        assertEquals(15000, entorno.getProperty("rutaexpress.envios.read-timeout", Integer.class));
    }

    @Test
    void beanSinPropiedadesUsaQuinceSegundos() {
        contexto.run(ctx -> assertEquals(Duration.ofMillis(15000),
                tiempoLectura(ctx.getBean("restTemplate", RestTemplate.class))));
    }

    @Test
    void mensajeriaKafkaConservaVeinticincoSegundos() {
        contexto.run(ctx -> assertEquals(Duration.ofMillis(25000),
                tiempoLectura(ctx.getBean("restTemplateMensajeriaKafka", RestTemplate.class))));
    }
}
