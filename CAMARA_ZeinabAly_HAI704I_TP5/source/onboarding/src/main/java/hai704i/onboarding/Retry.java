package hai704i.onboarding;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Bounded retry with growing delays. */
final class Retry {

    private static final Logger log = LoggerFactory.getLogger(Retry.class);

    /** Pause before the 2nd and before the 3rd attempt: so 3 attempts at most. */
    private static final long[] PAUSES_MS = {500, 1000};

    private Retry() { }

    /**
     * At most 3 attempts. Wait 500 ms then 1000 ms.
     * Retry only on ServiceUnreachable or on a 5xx ServiceRefused.
     *
     * <p>Only call it on an idempotent operation: when an attempt times out we do not know
     * whether it was executed, so the next attempt may be a replay.
     */
    static void run(Runnable action) {
        for (int attempt = 1; ; attempt++) {
            try {
                action.run();
                return;
            } catch (RuntimeException e) {
                boolean noAttemptLeft = attempt > PAUSES_MS.length;
                if (noAttemptLeft || !isOutage(e)) {
                    throw e; // a business refusal (4xx) will not change by waiting
                }
                long pause = PAUSES_MS[attempt - 1];
                log.warn("attempt {}/{} failed ({}), retrying in {} ms",
                        attempt, PAUSES_MS.length + 1, e.getMessage(), pause);
                if (!sleep(pause)) {
                    throw e; // interrupted: stop retrying
                }
            }
        }
    }

    /**
     * True when the failure is the fault of the remote service or of the network (no answer,
     * or a 5xx), false when the service answered with a refusal (4xx).
     */
    static boolean isOutage(RuntimeException failure) {
        return failure instanceof ServiceUnreachable
                || (failure instanceof ServiceRefused refused && refused.status() >= 500);
    }

    private static boolean sleep(long millis) {
        try {
            Thread.sleep(millis);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
