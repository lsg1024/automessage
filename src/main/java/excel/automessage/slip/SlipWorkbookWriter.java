package excel.automessage.slip;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.PageMargin;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

@Component
public class SlipWorkbookWriter {

    public byte[] write(List<String> cards, float rowHeight) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Sheet1");
            Font font = workbook.createFont();
            font.setFontName("맑은 고딕");
            font.setFontHeightInPoints((short) 10);

            CellStyle headerStyle = style(workbook, font);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            CellStyle cardStyle = style(workbook, font);
            cardStyle.setWrapText(true);

            addRow(sheet, "선택", headerStyle, 20);
            cards.forEach(card -> addRow(sheet, card, cardStyle, rowHeight));

            sheet.setColumnWidth(0, 36 * 256);
            for (PageMargin side : List.of(PageMargin.TOP, PageMargin.BOTTOM, PageMargin.LEFT, PageMargin.RIGHT)) {
                sheet.setMargin(side, 0.25);
            }
            sheet.setMargin(PageMargin.HEADER, 0.1);
            sheet.setMargin(PageMargin.FOOTER, 0.1);

            workbook.write(output);
            return output.toByteArray();
        } catch (IOException e) {
            throw new SlipException("인쇄용 엑셀을 만들지 못했습니다.", e);
        }
    }

    private CellStyle style(Workbook workbook, Font font) {
        CellStyle style = workbook.createCellStyle();
        style.setFont(font);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    private void addRow(Sheet sheet, String text, CellStyle style, float height) {
        Row row = sheet.createRow(sheet.getPhysicalNumberOfRows());
        row.setHeightInPoints(height);
        Cell cell = row.createCell(0);
        cell.setCellValue(text);
        cell.setCellStyle(style);
    }
}
