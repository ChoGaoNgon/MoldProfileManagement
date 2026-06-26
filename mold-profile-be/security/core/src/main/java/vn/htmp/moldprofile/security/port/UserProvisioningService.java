package vn.htmp.moldprofile.security.port;

/**
 * Provisions a local {@code users} row for a portal-authenticated identity. Implemented by the
 * consuming application (it owns persistence). Must be idempotent — called on every SSO bootstrap.
 */
public interface UserProvisioningService {
    /**
     * Upsert the local user keyed by emp_code. Inserts on first sight, otherwise refreshes the
     * portal uid and HR-sourced profile fields.
     *
     * @param empCode local identity (= MaNV)
     * @param uid     portal numeric uid
     * @param hr      HR directory record, or null when the directory has no entry yet
     */
    void provision(String empCode, long uid, HrEmployee hr);
}
