package cl.duoc.rutaexpress.bff.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
public class RestTemplateConfig {

    @Bean
    @Primary
    public RestTemplate restTemplate(
            @Value("${rutaexpress.envios.connect-timeout:3000}") int connectTimeout,
            @Value("${rutaexpress.envios.read-timeout:15000}") int readTimeout) {
        return crearRestTemplate(connectTimeout, readTimeout);
    }

    @Bean(name = "restTemplateMensajeriaKafka")
    public RestTemplate restTemplateMensajeriaKafka(
            @Value("${rutaexpress.mensajeria-kafka.connect-timeout:3000}") int connectTimeout,
            @Value("${rutaexpress.mensajeria-kafka.read-timeout:25000}") int readTimeout) {
        return crearRestTemplate(connectTimeout, readTimeout);
    }

    private RestTemplate crearRestTemplate(int connectTimeout, int readTimeout) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(connectTimeout))
                .build();

        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofMillis(readTimeout));

        return new RestTemplate(factory);
    }
}
