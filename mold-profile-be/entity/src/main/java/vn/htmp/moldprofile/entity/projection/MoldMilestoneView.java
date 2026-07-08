package vn.htmp.moldprofile.entity.projection;

import lombok.Data;

import java.util.Date;

/** 1 mốc kế hoạch của khuôn + cờ {@code late} suy runtime (SQL CASE), không lưu DB. */
@Data
public class MoldMilestoneView {
    private Long id;
    private String code;
    private String label;
    private Integer seq;
    private Date planDate;
    private Date actualDate;
    private Long trialId;
    private Integer late;
}
