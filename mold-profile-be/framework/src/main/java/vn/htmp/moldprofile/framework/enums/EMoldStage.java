package vn.htmp.moldprofile.framework.enums;

import lombok.Getter;

/** Giai đoạn vòng đời khuôn (CONTEXT §6). DB-code lưu ở cột molds.stage. */
@Getter
public enum EMoldStage {
    DEVELOP("develop"),
    HANDOVER("handover"),
    PRODUCTION("production"),
    MAINTENANCE("maintenance"),
    STORAGE("storage");

    private final String code;

    EMoldStage(String code) {
        this.code = code;
    }

    public static boolean isValid(String code) {
        for (EMoldStage s : values()) {
            if (s.code.equals(code)) {
                return true;
            }
        }
        return false;
    }
}
