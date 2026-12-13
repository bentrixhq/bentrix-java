package net.bentrix;

/** A laboratory not made over the span, or a run that did not start on it, with Bentrix's why. */
public final class EvalFailedException extends BentrixException {
    private static final long serialVersionUID = 1L;

    public final String ask, why;

    public EvalFailedException(String ask, String why) {
        super(why);
        this.ask = ask;
        this.why = why;
    }
}
