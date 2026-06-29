package vn.htmp.moldprofile.dto.masterdata.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import vn.htmp.moldprofile.entity.generator.MasterData;

/** View item của 1 bản ghi master_data. */
@Data
public class MasterDataItem {

    @Schema(description = "ID bản ghi")
    private Long id;

    @Schema(description = "Mã danh mục (vd documentCategory)")
    private String categoryCode;

    @Schema(description = "Giá trị lưu trong DB")
    private String value;

    @Schema(description = "Nhãn hiển thị (mặc định = value khi không truyền)")
    private String label;

    @Schema(description = "Thứ tự sắp xếp")
    private Integer sortOrder;

    @Schema(description = "Trạng thái active: 1=active, 0=inactive")
    private Short active;

    public static MasterDataItem from(MasterData entity) {
        MasterDataItem item = new MasterDataItem();
        item.setId(entity.getId());
        item.setCategoryCode(entity.getCategoryCode());
        item.setValue(entity.getValue());
        item.setLabel(entity.getLabel());
        item.setSortOrder(entity.getSortOrder());
        item.setActive(entity.getActive());
        return item;
    }
}
