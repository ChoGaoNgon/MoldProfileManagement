package vn.htmp.moldprofile.framework.constants;

import java.util.Set;

/** Ràng buộc file đính kèm thử khuôn (ảnh + hồ sơ). */
public final class TrialFile {
    public static final long MAX_SIZE_BYTES = 26_214_400L; // 25MB
    public static final Set<String> ALLOWED_EXT = Set.of("jpg","jpeg","png","webp","gif","pdf","doc","docx","xls","xlsx");
    public static final Set<String> IMAGE_EXT = Set.of("jpg","jpeg","png","webp","gif");
    private TrialFile() {}
}
