package net.bentrix;

/**
 * Every refusal or failure of this SDK, in Bentrix's own words: the root of {@link RpcException}, {@link ToolException}, {@link NotRunningException},
 * {@link PairingRefusedException}, {@link IncompatibleCatalogueException}, {@link JobFailedException}, {@link RefusedException},
 * {@link DeclinedByThePersonException}, {@link EvalFailedException} and {@link OutputRefusedException}. Unchecked.
 */
public class BentrixException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public BentrixException(String message) {
        super(message);
    }

    public BentrixException(String message, Throwable cause) {
        super(message, cause);
    }
}
