package vn.htmp.moldprofile.framework.enums;

import lombok.Getter;

/** Vòng đời files.status: STORED -> PROCESSING -> READY | FAILED (spec §6). */
@Getter
public enum EFileStatus {
    STORED("STORED"),
    PROCESSING("PROCESSING"),
    READY("READY"),
    FAILED("FAILED");

    private final String code;

    EFileStatus(String code) {
        this.code = code;
    }
}
