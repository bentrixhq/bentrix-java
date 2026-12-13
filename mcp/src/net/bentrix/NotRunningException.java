package net.bentrix;

/** Bentrix is not running: no endpoint file answers, or the one there is stale. */
public final class NotRunningException extends BentrixException {
    private static final long serialVersionUID = 1L;

    public NotRunningException(String message) {
        super(message);
    }
}
