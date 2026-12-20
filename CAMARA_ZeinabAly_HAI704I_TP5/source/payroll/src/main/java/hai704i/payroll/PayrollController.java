package hai704i.payroll;

import java.math.BigDecimal;
import java.net.URI;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Payroll service. It owns its data (in memory). Provided: do not modify. */
@RestController
@RequestMapping("/api/v1/payroll-accounts")
public class PayrollController {

    public record Account(String employeeId, BigDecimal monthlySalary) { }

    private final Map<String, Account> accounts = new ConcurrentHashMap<>();
    private final AtomicInteger failuresLeft;

    PayrollController(@Value("${payroll.fail-first:0}") int failFirst) {
        this.failuresLeft = new AtomicInteger(failFirst);
    }

    @GetMapping
    public Collection<Account> all() {
        return accounts.values();
    }

    /** Idempotent on employeeId: 201 when created, 200 when it already exists. */
    @PostMapping
    public ResponseEntity<Account> open(@RequestBody Account request) {
        if (failuresLeft.getAndUpdate(n -> Math.max(0, n - 1)) > 0) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "payroll temporarily unavailable");
        }
        Account previous = accounts.putIfAbsent(request.employeeId(), request);
        if (previous != null) {
            return ResponseEntity.ok(previous);
        }
        return ResponseEntity.created(URI.create("/api/v1/payroll-accounts/" + request.employeeId())).body(request);
    }

    /** Compensation. Always 204, even if there is nothing to delete. */
    @DeleteMapping("/{employeeId}")
    public ResponseEntity<Void> close(@PathVariable String employeeId) {
        accounts.remove(employeeId);
        return ResponseEntity.noContent().build();
    }
}
