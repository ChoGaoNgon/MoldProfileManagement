package vn.htmp.moldprofile.dto.mold.trial.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.RESPONSE;
import vn.htmp.moldprofile.entity.generator.MoldTrial;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Response danh sách ghi nhận thử khuôn của 1 khuôn (order seq ASC = cũ → mới).
 * Shape JSON: {@code { "data": [ {...}, ... ] }}.
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class MoldTrialListResponse extends RESPONSE {

    @JsonProperty("data")
    private List<TrialData> data;

    public static MoldTrialListResponse of(List<MoldTrial> trials, Map<Long, List<TrialFileData>> filesByTrial,
            Map<Long, List<ConditionData>> conditionsByTrial) {
        MoldTrialListResponse r = new MoldTrialListResponse();
        r.setData(trials.stream()
                .map(t -> TrialData.of(t, filesByTrial.getOrDefault(t.getId(), List.of()),
                        conditionsByTrial.getOrDefault(t.getId(), List.of())))
                .collect(Collectors.toList()));
        return r;
    }

    @Data
    public static class TrialData {
        private Long id;
        private Integer seq;
        private String type;
        private String result;
        private Integer trialNo;
        private String defects;
        private String place;
        private String note;
        private Date eventDate;
        private String createdBy;
        private List<TrialFileData> files;
        private Long milestoneId;
        private List<ConditionData> conditions;

        /** Overload dùng khi chưa có "hiện trạng" cần điền (record() khi request không gửi {@code conditions}). */
        public static TrialData of(MoldTrial t, List<TrialFileData> files) {
            return of(t, files, List.of());
        }

        public static TrialData of(MoldTrial t, List<TrialFileData> files, List<ConditionData> conditions) {
            TrialData d = new TrialData();
            d.setId(t.getId());
            d.setSeq(t.getSeq());
            d.setType(t.getType());
            d.setResult(t.getResult());
            d.setTrialNo(t.getTrialNo());
            d.setDefects(t.getDefects());
            d.setPlace(t.getPlace());
            d.setNote(t.getNote());
            d.setEventDate(t.getEventDate());
            d.setCreatedBy(t.getCreatedBy());
            d.setFiles(files);
            d.setMilestoneId(t.getMilestoneId());
            d.setConditions(conditions);
            return d;
        }
    }

    @Data
    @AllArgsConstructor
    public static class TrialFileData {
        private Long fileId;
        private String originalName;
        private String contentType;
        // Lombok sinh getter isImage() cho field đã có tiền tố "is" → Jackson tự strip "is" thành
        // property "image". @JsonProperty ép lại đúng key "isImage" (test/FE bám theo key này).
        @JsonProperty("isImage")
        private boolean isImage;
    }

    /** 1 dòng "hiện trạng" ghi nhận theo trial (bảng động: hạng mục/mô tả/mã lỗi/nguyên nhân/ảnh). */
    @Data
    @AllArgsConstructor
    public static class ConditionData {
        private Long id;
        private Integer seq;
        private String category;
        private String description;
        private String errorCode;
        private String cause;
        // Lombok sinh getter isResolved() (chuẩn cho boolean, KHÔNG có tiền tố "is" trong tên field
        // như TrialFileData.isImage) → Jackson map đúng property "resolved", không cần @JsonProperty.
        private boolean resolved;
        @JsonFormat(pattern = "yyyy-MM-dd")
        private Date resolvedAt;
        private List<TrialFileData> files;
    }
}
