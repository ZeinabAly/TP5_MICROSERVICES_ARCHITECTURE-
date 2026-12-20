package hai704i.onboarding;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class EquipmentClient {

    private record Request(String employeeId) { }
    private record Assignment(String employeeId, String laptopId) { }

    private final RestClient client;

    EquipmentClient(ClientFactory factory, @Value("${equipment.base}") String base) {
        this.client = factory.create(base);
    }

    /**
     * POST /api/v1/assignments. Returns the laptop identifier.
     * The equipment service is idempotent on employeeId: asking twice for the same employee
     * returns the same laptop (201 the first time, 200 afterwards), never a second one.
     */
    public String assign(String employeeId) {
        Assignment assignment = Remote.call("equipment", () -> client.post()
                .uri("/api/v1/assignments")
                .body(new Request(employeeId))
                .retrieve()
                .body(Assignment.class));
        return assignment.laptopId();
    }
}
