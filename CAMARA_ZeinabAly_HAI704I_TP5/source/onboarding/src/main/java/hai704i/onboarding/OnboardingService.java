package hai704i.onboarding;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** The orchestrator: it knows the steps, their order and their compensations. */
@Service
public class OnboardingService {

    private static final Logger log = LoggerFactory.getLogger(OnboardingService.class);

    private final EmployeeClient employees;
    private final PayrollClient payroll;
    private final EquipmentClient equipment;
    private final boolean compensation;

    OnboardingService(EmployeeClient employees, PayrollClient payroll, EquipmentClient equipment,
                      @Value("${onboarding.compensation:true}") boolean compensation) {
        this.employees = employees;
        this.payroll = payroll;
        this.equipment = equipment;
        this.compensation = compensation;
    }

    /**
     * Saga in three local transactions, each one in its own service:
     * <ol>
     *   <li>create the employee (compensation: delete it);</li>
     *   <li>open the payroll account (compensation: close it);</li>
     *   <li>assign a laptop (last step: nothing to compensate).</li>
     * </ol>
     */
    public OnboardingResult onboard(NewEmployee e) {
        String id = e.matricule();
        // One new key per onboarding request
        String key = UUID.randomUUID().toString();

        // Step 1: employee. If it fails nothing was done yet, so there is nothing to compensate.
        // The error (409 duplicate, 422 invalid, 503 unreachable...) goes back to the caller.
        employees.create(e, key);
        log.info("[{}] step 1 done: employee created", id);

        // Step 2: payroll. An outage is retried (3A/3B: the operation is idempotent).
        try {
            Retry.run(() -> payroll.open(id, e.salaireMensuel()));
            log.info("[{}] step 2 done: payroll account opened", id);
        } catch (ServiceRefused | ServiceUnreachable failure) {
            log.warn("[{}] step 2 failed: {}", id, failure.getMessage());
            // Even on a timeout the account may exist: closing it is harmless if it does not.
            undo(id);
            throw new OnboardingFailed("onboarding of " + id + " cancelled: " + failure.getMessage(),
                    Retry.isOutage(failure));
        }

        // Step 3: equipment.
        try {
            String laptopId = equipment.assign(id);
            log.info("[{}] step 3 done: laptop {} assigned", id, laptopId);
            return new OnboardingResult(id, "COMPLETED", laptopId);
        } catch (ServiceRefused | ServiceUnreachable failure) {
            if (Retry.isOutage(failure)) {
                // TODO 3C: no answer or a 5xx. The employee and the payroll account are valid, and
                // the laptop can be assigned later (the call is idempotent): keep them and say it.
                log.warn("[{}] step 3 unavailable ({}): keeping the employee and the payroll account",
                        id, failure.getMessage());
                return new OnboardingResult(id, "EQUIPMENT_PENDING", null);
            }
            // A 4xx is a definitive refusal (for example no stock): undo everything.
            log.warn("[{}] step 3 refused: {}", id, failure.getMessage());
            undo(id);
            throw new OnboardingFailed("onboarding of " + id + " cancelled: " + failure.getMessage(), false);
        }
    }

    /**
     * Compensations, in the reverse order of the steps: the payroll account, then the employee.
     * onboarding.compensation=false switches them off. It exists only to observe, in step 2,
     * what the naive chain leaves behind; it is always true in normal use.
     */
    private void undo(String id) {
        if (!compensation) {
            log.warn("[{}] compensation disabled: the employee and the payroll account stay in place", id);
            return;
        }
        compensate("close payroll account of " + id, () -> payroll.close(id));
        compensate("delete employee " + id, () -> employees.delete(id));
    }

    /** A failing compensation must not stop the next ones. */
    private void compensate(String name, Runnable action) {
        try {
            action.run();
            log.info("compensation done: {}", name);
        } catch (RuntimeException e) {
            log.error("compensation FAILED: {}", name, e);
        }
    }
}
