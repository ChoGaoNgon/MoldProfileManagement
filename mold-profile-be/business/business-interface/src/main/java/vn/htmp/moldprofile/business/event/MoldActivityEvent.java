package vn.htmp.moldprofile.business.event;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import vn.htmp.moldprofile.framework.enums.EActivityEntityType;

/**
 * Sự kiện thay đổi trong domain khuôn để ghi activity_log (publish bởi service tầng business).
 * Bao trùm cả khuôn ({@link #forMold}) lẫn sản phẩm của khuôn ({@link #forProduct}).
 * {@code moldId} luôn trỏ về khuôn liên quan để lọc nhật ký theo khuôn; {@code entityId} là khoá
 * của thực thể bị tác động trực tiếp (khuôn hoặc sản phẩm).
 */
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class MoldActivityEvent {
    private final String action;      // EActivityAction.getCode()
    private final String entityType;  // EActivityEntityType.getCode()
    private final Long entityId;      // khoá thực thể bị tác động (moldId hoặc productId)
    private final Long moldId;        // khuôn liên quan (để lọc nhật ký theo khuôn)
    private final String code;
    private final String summary;
    private final String detailJson;  // nullable

    /** Sự kiện trên chính khuôn (CREATE/UPDATE/DELETE) — entityId = moldId. */
    public static MoldActivityEvent forMold(String action, Long moldId, String code,
            String summary, String detailJson) {
        return new MoldActivityEvent(action, EActivityEntityType.MOLD.getCode(),
                moldId, moldId, code, summary, detailJson);
    }

    /** Sự kiện trên sản phẩm của khuôn (thêm = CREATE / xóa = DELETE) — entityId = productId. */
    public static MoldActivityEvent forProduct(String action, Long productId, Long moldId,
            String code, String summary) {
        return new MoldActivityEvent(action, EActivityEntityType.MOLD_PRODUCT.getCode(),
                productId, moldId, code, summary, null);
    }

    /** Sự kiện ghi nhận thử khuôn (luôn CREATE — mold_trials là append-only) — entityId = trialId. */
    public static MoldActivityEvent forTrial(String action, Long trialId, Long moldId, String code, String summary) {
        return new MoldActivityEvent(action, EActivityEntityType.MOLD_TRIAL.getCode(), trialId, moldId, code, summary, null);
    }

    /** Sự kiện trên phiếu sửa chữa khuôn (tạo/bắt đầu/hoàn tất/sửa) — entityId = repairId. */
    public static MoldActivityEvent forRepair(String action, Long repairId, Long moldId, String code,
            String summary, String detailJson) {
        return new MoldActivityEvent(action, EActivityEntityType.MOLD_REPAIR.getCode(), repairId, moldId, code, summary, detailJson);
    }
}
