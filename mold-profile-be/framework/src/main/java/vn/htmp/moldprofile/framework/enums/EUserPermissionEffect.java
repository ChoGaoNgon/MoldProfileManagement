package vn.htmp.moldprofile.framework.enums;

import lombok.Getter;

@Getter
public enum EUserPermissionEffect {
    GRANT("GRANT"),
    DENY("DENY");

    private final String code;

    EUserPermissionEffect(String code) {
        this.code = code;
    }

    public static EUserPermissionEffect ofCode(String code) {
        for (EUserPermissionEffect v : values()) {
            if (v.code.equals(code)) return v;
        }
        throw new IllegalArgumentException("Unknown effect: " + code);
    }
}
