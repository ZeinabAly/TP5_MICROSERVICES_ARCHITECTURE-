package hai704i.onboarding;

/** The saga was aborted and compensated. */
public class OnboardingFailed extends RuntimeException {
    private final boolean outage;

    public OnboardingFailed(String message, boolean outage) {
        super(message);
        this.outage = outage;
    }

    public boolean outage() { return outage; }
}
