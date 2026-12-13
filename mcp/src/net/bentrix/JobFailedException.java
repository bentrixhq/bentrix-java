package net.bentrix;

/** A long operation ended failed or cancelled. */
public final class JobFailedException extends BentrixException {
    private static final long serialVersionUID = 1L;

    public JobFailedException(String message) {
        super(message);
    }
}
