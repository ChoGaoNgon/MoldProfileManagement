package vn.htmp.moldprofile.business.event;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Sự kiện thay đổi khuôn để ghi activity_log (publish bởi MoldServiceImpl). */
@Getter
@RequiredArgsConstructor
public class MoldActivityEvent {
    private final String action;      // EActivityAction.getCode()
    private final Long moldId;
    private final String code;
    private final String summary;
    private final String detailJson;  // nullable
}
