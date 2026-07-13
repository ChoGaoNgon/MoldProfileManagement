package vn.htmp.moldprofile.framework.enums;

import lombok.Getter;

/** Loại thực thể của một dòng activity_log (mở rộng cho P2–P5). */
@Getter
public enum EActivityEntityType {
    MOLD("MOLD"),
    MOLD_PRODUCT("MOLD_PRODUCT"),
    MOLD_TRIAL("MOLD_TRIAL"),
    MOLD_REPAIR("MOLD_REPAIR");

    private final String code;

    EActivityEntityType(String code) {
        this.code = code;
    }
}
