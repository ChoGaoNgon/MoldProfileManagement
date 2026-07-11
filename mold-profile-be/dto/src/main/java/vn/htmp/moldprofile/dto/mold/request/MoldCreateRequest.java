package vn.htmp.moldprofile.dto.mold.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.beans.BeanUtils;
import vn.htmp.moldprofile.dto.common.REQUEST;
import vn.htmp.moldprofile.dto.mold.dxo.MoldCreateDxo;

import java.lang.reflect.InvocationTargetException;
import java.math.BigDecimal;
import java.util.Date;

@Data
public class MoldCreateRequest extends REQUEST {

    @Schema(example = "K_FE3-V353-000-11A")
    @NotBlank
    @Size(max = 100)
    private String code;

    @NotBlank
    @Size(max = 255)
    private String name;

    @NotBlank
    private String customer;

    private String model;
    private String hiCode;
    private String dieNo;
    private String type;
    private Integer cavity;
    private String gateType;
    private Integer hotRunner;
    private String waterScrew;
    private Integer oilValve;
    private BigDecimal weight;
    private String sprueDia;
    private Integer locatingRing;
    private String size;
    private String surface;
    private Integer insertSets;
    private Integer lifters;
    private Integer sliders;
    private Integer datePins;
    private Integer connectors;
    private Integer gasCoils;
    private Integer dateYear;
    private Integer dateMonth;
    private Integer dateDay;
    private String moldTemp;
    private String plasticColor;
    private String plasticProp;
    private String coreMaterial;
    private String specialNote;
    private Date receiveDate;
    private String hskClass;
    private String hskPos;
    private String moldPos;
    private String condition;
    private String status;
    private String runnerType;
    private Long warrantyShots;

    @NotNull
    @Positive
    private Long maintShotThreshold = 100000L;

    @NotNull
    @Min(1)
    @Max(730)
    private Integer maxMaintDays = 240;

    @Schema(description = "Số shot ban đầu khi tạo khuôn — set cả total_shots lẫn shots_after_maint", example = "0")
    @PositiveOrZero
    private Long initialShots = 0L;

    private String maintNote;
    private String note;

    @Override
    public MoldCreateDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        MoldCreateDxo dxo = new MoldCreateDxo();
        BeanUtils.copyProperties(this, dxo);
        return dxo;
    }
}
