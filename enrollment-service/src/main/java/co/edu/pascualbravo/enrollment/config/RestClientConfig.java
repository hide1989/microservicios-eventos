package co.edu.pascualbravo.enrollment.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class RestClientConfig {

    @Value("${student.service.url}")
    private String studentServiceUrl;

    @Bean
    public RestClient restClient() {
        return RestClient.builder()
            .baseUrl(studentServiceUrl)
            .build();
    }
}
