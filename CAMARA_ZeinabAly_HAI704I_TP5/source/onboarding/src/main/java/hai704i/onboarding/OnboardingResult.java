package hai704i.onboarding;

/** status is COMPLETED or EQUIPMENT_PENDING. */
public record OnboardingResult(String employeeId, String status, String laptopId) { }
