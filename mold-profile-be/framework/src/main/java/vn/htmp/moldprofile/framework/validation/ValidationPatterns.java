package vn.htmp.moldprofile.framework.validation;

/**
 * Reusable regex strings for jakarta validation @Pattern annotations.
 * Must be public static final String (annotation compile-time constant).
 */
public final class ValidationPatterns {

    public static final String HTTP_METHOD = "GET|POST|PUT|DELETE|PATCH|OPTIONS|HEAD|\\*";

    public static final String ABSOLUTE_PATH = "^/.*";

    public static final String GRANT_OR_DENY = "GRANT|DENY";

    private ValidationPatterns() {}
}
