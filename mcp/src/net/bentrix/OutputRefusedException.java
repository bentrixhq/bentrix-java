package net.bentrix;

/** A refusal in Bentrix's words, raised before anything is sent. */
public final class OutputRefusedException extends BentrixException {
    private static final long serialVersionUID = 1L;

    public OutputRefusedException(String m) {
        super(m);
    }
}
