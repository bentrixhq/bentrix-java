package net.bentrix;

/** A JSON-RPC error: the request itself was refused. */
public final class RpcException extends BentrixException {
    private static final long serialVersionUID = 1L;

    public final long code;
    /** The wait a busy answer names, in milliseconds; 0 when it names none. */
    public final long retryAfterMs;

    public RpcException(long code, String message) {
        this(code, message, 0);
    }

    public RpcException(long code, String message, long retryAfterMs) {
        super("[" + code + "] " + message);
        this.code = code;
        this.retryAfterMs = retryAfterMs;
    }
}
