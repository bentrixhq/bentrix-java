package net.bentrix;

/** The person's No on the evaluation's sheet. Not a failure: nothing was made or fetched. */
public final class DeclinedByThePersonException extends BentrixException {
    private static final long serialVersionUID = 1L;

    public final String ask;

    public DeclinedByThePersonException(String ask) {
        super("the person declined " + ask);
        this.ask = ask;
    }
}
