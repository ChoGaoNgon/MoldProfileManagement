package vn.htmp.moldprofile.framework.enums;

import lombok.Getter;

@Getter
public enum EPermissionCode {
    USER_READ("USER_READ"),
    USER_WRITE("USER_WRITE"),
    PERMISSION_MANAGE("permission.manage"),
    MOLD_VIEW("mold.view"),
    MOLD_CREATE("mold.create"),
    MOLD_EDIT("mold.edit"),
    MOLD_DELETE("mold.delete");

    private final String code;

    EPermissionCode(String code) {
        this.code = code;
    }
}
