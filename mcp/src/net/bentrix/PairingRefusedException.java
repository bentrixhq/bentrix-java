package net.bentrix;

/** Bentrix refused the pairing: the secret, or the name, was not accepted. */
public final class PairingRefusedException extends BentrixException {
    private static final long serialVersionUID = 1L;

    public PairingRefusedException(String message) {
        super(message);
    }
}
