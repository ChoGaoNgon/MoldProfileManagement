package jp.co.htkk.dto.common;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public abstract class PaginatedListDxo extends DXO {
    private Integer pageNum;
    private Integer pageSize;
}
