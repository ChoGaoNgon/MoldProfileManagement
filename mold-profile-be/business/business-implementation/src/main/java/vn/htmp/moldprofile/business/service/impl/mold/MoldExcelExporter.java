package vn.htmp.moldprofile.business.service.impl.mold;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;
import vn.htmp.moldprofile.entity.generator.Mold;
import vn.htmp.moldprofile.framework.enums.EMoldStatus;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;

/**
 * Sinh workbook Excel danh sách khuôn (cột theo prototype ToolingHub).
 * Hiện sinh sheet phẳng (header đậm). TODO(slice-1+): khi có file mẫu, thay bằng
 * new XSSFWorkbook(getClass().getResourceAsStream("/excel/molds-template.xlsx")) rồi đổ data từ dòng N.
 */
@Component
public class MoldExcelExporter {

    private static final String[] HEADERS = {
            "No", "Mã khuôn", "Mã sản phẩm", "Vật liệu", "Số cavity",
            "Runner", "Vòng ring", "Kích thước", "Tình trạng"
    };

    public byte[] buildWorkbook(List<Mold> molds, Map<Long, List<String>> productCodesByMold) {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Danh sách khuôn");

            CellStyle headerStyle = wb.createCellStyle();
            Font bold = wb.createFont();
            bold.setBold(true);
            headerStyle.setFont(bold);

            Row header = sheet.createRow(0);
            for (int c = 0; c < HEADERS.length; c++) {
                Cell cell = header.createCell(c);
                cell.setCellValue(HEADERS[c]);
                cell.setCellStyle(headerStyle);
            }

            int r = 1;
            for (Mold m : molds) {
                Row row = sheet.createRow(r);
                List<String> codes = productCodesByMold.getOrDefault(m.getMoldId(), List.of());
                row.createCell(0).setCellValue(r);                       // No
                row.createCell(1).setCellValue(nz(m.getCode()));
                row.createCell(2).setCellValue(String.join(", ", codes));
                row.createCell(3).setCellValue(nz(m.getCoreMaterial()));
                if (m.getCavity() != null) row.createCell(4).setCellValue(m.getCavity());
                row.createCell(5).setCellValue(nz(m.getRunnerType()));
                if (m.getLocatingRing() != null) row.createCell(6).setCellValue(m.getLocatingRing());
                row.createCell(7).setCellValue(nz(m.getSize()));
                row.createCell(8).setCellValue(statusLabel(m.getStatus()));
                r++;
            }
            for (int c = 0; c < HEADERS.length; c++) sheet.autoSizeColumn(c);

            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Không tạo được file Excel danh sách khuôn", e);
        }
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private static String statusLabel(String code) {
        EMoldStatus s = EMoldStatus.fromCode(code);
        return s != null ? s.getLabel() : nz(code);
    }
}
