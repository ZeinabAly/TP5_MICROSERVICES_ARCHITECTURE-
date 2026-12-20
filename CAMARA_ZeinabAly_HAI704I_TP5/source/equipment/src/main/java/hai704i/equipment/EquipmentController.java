package hai704i.equipment;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Equipment service. It owns its data (in memory). Provided: do not modify. */
@RestController
@RequestMapping("/api/v1/assignments")
public class EquipmentController {

    public record Request(String employeeId) { }
    public record Assignment(String employeeId, String laptopId) { }

    private final Map<String, Assignment> assignments = new LinkedHashMap<>();
    private final int stock;
    private final long delayMs;
    private int sequence;

    EquipmentController(@Value("${equipment.stock:2}") int stock,
                        @Value("${equipment.delay-ms:0}") long delayMs) {
        this.stock = stock;
        this.delayMs = delayMs;
    }

    @GetMapping
    public synchronized java.util.List<Assignment> all() {
        return java.util.List.copyOf(assignments.values());
    }

    /** Idempotent on employeeId. 409 when no laptop is left. */
    @PostMapping
    public ResponseEntity<Assignment> assign(@RequestBody Request request) throws InterruptedException {
        Thread.sleep(delayMs);
        synchronized (this) {
            Assignment existing = assignments.get(request.employeeId());
            if (existing != null) {
                return ResponseEntity.ok(existing);
            }
            if (assignments.size() >= stock) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "no laptop left in stock");
            }
            Assignment created = new Assignment(request.employeeId(), "LAPTOP-" + (++sequence));
            assignments.put(request.employeeId(), created);
            return ResponseEntity.created(URI.create("/api/v1/assignments/" + request.employeeId())).body(created);
        }
    }

    @DeleteMapping("/{employeeId}")
    public synchronized ResponseEntity<Void> release(@PathVariable String employeeId) {
        assignments.remove(employeeId);
        return ResponseEntity.noContent().build();
    }
}
