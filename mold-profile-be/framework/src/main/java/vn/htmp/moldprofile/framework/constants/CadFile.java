package vn.htmp.moldprofile.framework.constants;

import java.util.Set;

/** Ràng buộc upload file CAD (CONTEXT §16.2). */
public final class CadFile {
    /** 200MB. */
    public static final long MAX_SIZE_BYTES = 209_715_200L;
    /** Whitelist phần mở rộng (lowercase, không dấu chấm). */
    public static final Set<String> ALLOWED_EXT = Set.of("elt", "dwg", "gltf", "glb", "ifc", "stp");

    private CadFile() {
    }
}
