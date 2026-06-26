package vn.htmp.moldprofile.dto.common;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import vn.htmp.moldprofile.framework.constants.Pagination;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public abstract class PaginatedListRequest extends REQUEST {

    @Schema(description = "1-based page number", example = "1")
    @NotNull
    @Min(1)
    private Integer pageNum = Pagination.DEFAULT_PAGE_NUM;

    @Schema(description = "page size (capped at " + Pagination.MAX_PAGE_SIZE + ")", example = "20")
    @NotNull
    @Min(1)
    @Max(Pagination.MAX_PAGE_SIZE)
    private Integer pageSize = Pagination.DEFAULT_PAGE_SIZE;
}
