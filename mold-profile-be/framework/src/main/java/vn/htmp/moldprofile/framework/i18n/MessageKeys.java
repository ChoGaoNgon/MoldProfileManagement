package vn.htmp.moldprofile.framework.i18n;

/**
 * Durable catalog of i18n message keys. Actual translations live in
 * application/api/src/main/resources/messages_*.properties (TODO: extract).
 */
public final class MessageKeys {

    // RBAC errors
    public static final String ERROR_PERMISSION_UNKNOWN = "error.permission.unknown";
    public static final String ERROR_ROUTE_CONFLICT = "error.route.conflict";
    public static final String ERROR_ROUTE_PATTERN_INVALID = "error.route.pattern_invalid";
    public static final String ERROR_USER_NOT_FOUND = "error.user.not_found";
    public static final String ERROR_PERMISSION_ALREADY_PRESENT = "error.permission.already_present";
    public static final String ERROR_SELF_LOCK_PERMISSION_MANAGE = "error.permission.self_lock";

    private MessageKeys() {}
}
