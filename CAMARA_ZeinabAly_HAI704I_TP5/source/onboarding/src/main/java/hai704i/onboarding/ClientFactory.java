package hai704i.onboarding;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Builds one RestClient per remote service. */
@Component
public class ClientFactory {

    private final RestClient.Builder builder;
    private final Duration timeout;

    ClientFactory(RestClient.Builder builder, @Value("${remote.timeout-ms:2000}") long timeoutMs) {
        this.builder = builder;
        this.timeout = Duration.ofMillis(timeoutMs);
    }

    public RestClient create(String baseUrl) {
        // TODO 3A: a connect timeout (no TCP connection within the delay) and a read timeout
        // (connected, but no answer within the delay). Without them a silent service would
        // block the orchestrator thread forever. The value comes from remote.timeout-ms.
        HttpClientSettings settings = HttpClientSettings.defaults()
                .withConnectTimeout(timeout)
                .withReadTimeout(timeout);
        return builder.clone()
                .baseUrl(baseUrl)
                .requestFactory(ClientHttpRequestFactoryBuilder.detect().build(settings))
                .build();
    }
}
