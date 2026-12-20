package hai704i.onboarding;

/** The remote service answered with an error status. */
public class ServiceRefused extends RuntimeException {
    private final String service;
    private final int status;

    public ServiceRefused(String service, int status) {
        super(service + " answered " + status);
        this.service = service;
        this.status = status;
    }

    public String service() { return service; }
    public int status() { return status; }
}
