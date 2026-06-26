package vn.htmp.moldprofile.security.port;

/**
 * Access gate backed by the external codien permission DB (MySQL, read-only).
 *
 * <p>Identity here is the numeric portal {@code uid} (NOT the local emp_code) — codien is keyed by
 * numeric employee id. The gate is the real authorization boundary for portal SSO: SUPERADMIN users
 * only need to exist in codien; everyone else must be granted the {@code MOLD_PROFILE} permission.
 *
 * <p>Implementations MUST fail closed: when codien is unreachable/errors, throw
 * {@link GateUnavailableException} so the caller can deny access rather than letting users through.
 */
public interface MoldProfileAccessGate {

    /** @return true if the portal user (by numeric uid) exists in codien. Used for SUPERADMIN. */
    boolean exists(long uid);

    /** @return true if codien grants the user the MOLD_PROFILE permission. Used for normal users. */
    boolean hasMoldProfile(long uid);
}
