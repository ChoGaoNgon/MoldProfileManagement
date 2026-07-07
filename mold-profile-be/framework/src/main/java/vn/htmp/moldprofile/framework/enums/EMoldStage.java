package vn.htmp.moldprofile.framework.enums;

import lombok.Getter;

/** Giai đoạn vòng đời khuôn (CONTEXT §6). DB-code lưu ở cột molds.stage. */
@Getter
public enum EMoldStage {
    DEVELOP("develop", "Đang phát triển"),
    HANDOVER("handover", "Chờ bàn giao"),
    PRODUCTION("production", "Đang sản xuất"),
    MAINTENANCE("maintenance", "Đang bảo trì"),
    STORAGE("storage", "Lưu kho");

    private final String code;
    private final String label;

    EMoldStage(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static boolean isValid(String code) {
        for (EMoldStage s : values()) {
            if (s.code.equals(code)) {
                return true;
            }
        }
        return false;
    }

    public static EMoldStage fromCode(String code) {
        for (EMoldStage s : values()) {
            if (s.code.equals(code)) {
                return s;
            }
        }
        return null;
    }
}
