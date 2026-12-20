package hai704i.onboarding;

/** No answer at all: connection refused or timeout. */
public class ServiceUnreachable extends RuntimeException {
    public ServiceUnreachable(String service, Throwable cause) {
        super(service + " is unreachable", cause);
    }
}
