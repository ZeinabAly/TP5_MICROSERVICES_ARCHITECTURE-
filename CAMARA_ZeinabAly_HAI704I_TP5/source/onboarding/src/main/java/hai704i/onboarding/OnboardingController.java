package hai704i.onboarding;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** HTTP front of the orchestrator. Provided: do not modify. */
@RestController
public class OnboardingController {

    private final OnboardingService service;

    OnboardingController(OnboardingService service) {
        this.service = service;
    }

    @PostMapping("/api/v1/onboardings")
    public ResponseEntity<OnboardingResult> onboard(@RequestBody NewEmployee employee) {
        OnboardingResult result = service.onboard(employee);
        if ("EQUIPMENT_PENDING".equals(result.status())) {
            return ResponseEntity.accepted().body(result);
        }
        return ResponseEntity.created(URI.create("/api/v1/onboardings/" + result.employeeId())).body(result);
    }

    @ExceptionHandler(OnboardingFailed.class)
    ProblemDetail failed(OnboardingFailed e) {
        return problem(e.outage() ? HttpStatus.SERVICE_UNAVAILABLE : HttpStatus.CONFLICT, e);
    }

    @ExceptionHandler(ServiceRefused.class)
    ProblemDetail refused(ServiceRefused e) {
        return problem(e.status() < 500 ? HttpStatus.valueOf(e.status()) : HttpStatus.BAD_GATEWAY, e);
    }

    @ExceptionHandler(ServiceUnreachable.class)
    ProblemDetail unreachable(ServiceUnreachable e) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, e);
    }

    @ExceptionHandler(UnsupportedOperationException.class)
    ProblemDetail todo(UnsupportedOperationException e) {
        return problem(HttpStatus.NOT_IMPLEMENTED, e);
    }

    private static ProblemDetail problem(HttpStatus status, Exception e) {
        return ProblemDetail.forStatusAndDetail(status, e.getMessage());
    }
}
