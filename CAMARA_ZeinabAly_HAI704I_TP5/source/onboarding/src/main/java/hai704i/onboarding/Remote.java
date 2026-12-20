package hai704i.onboarding;

import java.util.function.Supplier;

import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

/** Same idea as ClientEmploye.appeler in Lab 3. Provided. */
final class Remote {
    private Remote() { }

    static <T> T call(String service, Supplier<T> request) {
        try {
            return request.get();
        } catch (RestClientResponseException e) {
            throw new ServiceRefused(service, e.getStatusCode().value());
        } catch (ResourceAccessException e) {
            throw new ServiceUnreachable(service, e);
        }
    }
}
