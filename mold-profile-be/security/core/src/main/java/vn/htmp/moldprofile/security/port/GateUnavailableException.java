package vn.htmp.moldprofile.security.port;

/**
 * Thrown by a {@link MoldProfileAccessGate} implementation when the backing codien store cannot be
 * reached or queried. The SSO bootstrap flow translates this into an access denial (fail-closed):
 * if we cannot prove the user is allowed, we deny.
 */
public class GateUnavailableException extends RuntimeException {
    public GateUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
