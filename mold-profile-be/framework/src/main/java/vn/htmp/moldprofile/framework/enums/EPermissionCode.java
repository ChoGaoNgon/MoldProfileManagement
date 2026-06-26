package vn.htmp.moldprofile.framework.enums;

import lombok.Getter;

@Getter
public enum EPermissionCode {
    USER_READ("USER_READ"),
    USER_WRITE("USER_WRITE"),
    RBAC_MANAGE("RBAC_MANAGE");

    private final String code;

    EPermissionCode(String code) {
        this.code = code;
    }
}
