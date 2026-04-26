package dev.denismasterherobrine.finale.arenalobbygateway.queue;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Open/closed gate for new queue admissions. The supervisor's
 * {@code PAUSE_NEW_SESSIONS} action sets this closed; {@code RESUME_SESSIONS}
 * opens it again. Read by the GUI handler and the {@code /arena} command before
 * sending JOIN_QUEUE.
 */
public final class QueueAdmissionGate {

    private final AtomicBoolean open = new AtomicBoolean(true);

    public boolean isOpen() {
        return open.get();
    }

    public void close() {
        open.set(false);
    }

    public void openGate() {
        open.set(true);
    }
}
