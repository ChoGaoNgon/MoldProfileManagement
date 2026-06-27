package vn.htmp.moldprofile.security.web.dto;

import java.util.List;

/**
 * Response of {@code GET /auth/session}: the freshly issued local JWT, the resolved user, and the
 * user's effective permission codes ({@code ["*"]} for superadmin).
 */
public record SessionResponse(String token, UserDto user, List<String> permissions) {

    public record UserDto(String empCode, String fullName, String role, boolean superadmin) {
    }
}
