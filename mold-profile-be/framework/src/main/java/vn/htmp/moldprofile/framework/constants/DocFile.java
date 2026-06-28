package vn.htmp.moldprofile.framework.constants;

import java.util.Set;

/** Ràng buộc upload tài liệu (thư viện chung). */
public final class DocFile {
    /** 200MB. */
    public static final long MAX_SIZE_BYTES = 209_715_200L;
    /** Whitelist phần mở rộng (lowercase, không dấu chấm). */
    public static final Set<String> ALLOWED_EXT = Set.of("pdf", "doc", "docx", "xls", "xlsx", "dwg");

    private DocFile() {
    }
}
