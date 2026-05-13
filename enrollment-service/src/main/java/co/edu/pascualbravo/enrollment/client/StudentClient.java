package co.edu.pascualbravo.enrollment.client;

import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.util.Optional;

@Component
public class StudentClient {

    private final RestClient restClient;

    public StudentClient(RestClient restClient) {
        this.restClient = restClient;
    }

    public Optional<StudentDto> findById(String id) {
        try {
            StudentDto dto = restClient.get()
                .uri("/students/{id}", id)
                .retrieve()
                .body(StudentDto.class);
            return Optional.ofNullable(dto);
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (ResourceAccessException e) {
            throw new ServiceUnavailableException("student-service no disponible: " + e.getMessage());
        }
    }
}
