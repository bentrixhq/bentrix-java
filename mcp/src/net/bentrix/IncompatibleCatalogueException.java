package net.bentrix;

/** The server's catalogue is on another major line than this SDK's. */
public final class IncompatibleCatalogueException extends BentrixException {
    private static final long serialVersionUID = 1L;

    public IncompatibleCatalogueException(String message) {
        super(message);
    }
}
