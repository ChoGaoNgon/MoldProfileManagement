package vn.htmp.moldprofile.framework.enums;
import lombok.Getter;

/** Loại bước ghi nhận thử khuôn (NMD). DB-code cột mold_trials.type. */
@Getter
public enum EMoldTrialType {
    RECEIVE("receive"), TRIAL("trial"), SEND("send"), FIXED("fixed");
    private final String code;
    EMoldTrialType(String code) { this.code = code; }
    public static boolean isValid(String code) {
        for (EMoldTrialType t : values()) if (t.code.equals(code)) return true;
        return false;
    }
}
