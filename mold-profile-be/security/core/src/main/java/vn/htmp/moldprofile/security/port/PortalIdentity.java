package vn.htmp.moldprofile.security.port;

/**
 * Identity decoded from the portal's {@code access_token} cookie (signature NOT verified).
 *
 * @param maNV employee code (= local emp_code identity)
 * @param uid  numeric portal user id (used only to query the codien access gate)
 * @param role portal role string (e.g. {@code SUPERADMIN}, {@code USER})
 */
public record PortalIdentity(String maNV, long uid, String role) {
}
