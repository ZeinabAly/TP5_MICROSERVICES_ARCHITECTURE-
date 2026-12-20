package hai704i.onboarding;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Provided complete: use it as the model for the two other clients. */
@Component
public class EmployeeClient {

    private final RestClient client;

    EmployeeClient(ClientFactory factory, @Value("${employee.base}") String base) {
        this.client = factory.create(base);
    }

    public void create(NewEmployee employee, String idempotencyKey) {
        Remote.call("employee", () -> client.post()
                .uri("/api/v1/employes")
                .header("Idempotency-Key", idempotencyKey)
                .body(employee)
                .retrieve()
                .toBodilessEntity());
    }

    public void delete(String employeeId) {
        Remote.call("employee", () -> client.delete()
                .uri("/api/v1/employes/{id}", employeeId)
                .retrieve()
                .toBodilessEntity());
    }
}
