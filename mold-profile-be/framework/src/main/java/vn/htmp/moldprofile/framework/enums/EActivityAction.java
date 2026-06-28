package vn.htmp.moldprofile.framework.enums;

import lombok.Getter;

/** Loại hành động ghi vào activity_log. */
@Getter
public enum EActivityAction {
    CREATE("CREATE"),
    UPDATE("UPDATE"),
    DELETE("DELETE");

    private final String code;

    EActivityAction(String code) {
        this.code = code;
    }
}
