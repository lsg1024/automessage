package excel.automessage.slip;

import excel.automessage.scraping.ExcelDownloadService;
import excel.automessage.scraping.KhanExportType;
import excel.automessage.service.file.ExcelFileStore;
import org.apache.poi.ss.usermodel.PageMargin;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

class SlipServiceTest {

    private static final String CUSTOMER = "<table><tr><th>No</th><th>거 래처</th><th>모델</th><th>사이즈</th><th>재질</th>"
            + "<th>색상</th><th>금중량</th><th>중심스톤</th><th>기타설명</th></tr>"
            + "<tr><td>1</td><td>&nbsp;가나 </td><td>R1</td><td>12</td><td>14K</td><td>W</td><td>3.2</td><td>큐빅</td><td>급함</td></tr>"
            + "<tr><td></td><td>빈줄</td></tr>"
            + "<tr><td>합계</td><td>1</td></tr></table>";
    private static final String STORE = "<table><tr><td>접수번호</td><td>매장</td><td>접수일</td><td>출고일</td>"
            + "<td>제조번호</td><td>사이즈</td><td>재질</td><td>색상</td><td>중심스톤</td><td>비고</td></tr>"
            + "<tr><td>9</td><td>종로</td><td>2026-01-05</td><td>2026-01-08</td><td>M7</td><td>11</td><td>18K</td>"
            + "<td></td><td>루비</td><td>광택</td></tr></table>";

    @TempDir
    private Path directory;
    private final ExcelDownloadService excelDownloadService = mock(ExcelDownloadService.class);
    private SlipService service;

    @BeforeEach
    void setUp() {
        service = new SlipService(new SlipSheetReader(), new SlipWorkbookWriter(),
                new ExcelFileStore(directory.toString()), excelDownloadService);
    }

    @Test
    @DisplayName("거래처 전표는 합계와 번호 없는 행을 빼고 만든다")
    void customer() throws IOException {
        try (Workbook workbook = open(export(service.preview("판매", CUSTOMER.getBytes(StandardCharsets.UTF_8))))) {
            Sheet sheet = workbook.getSheetAt(0);

            assertThat(sheet.getPhysicalNumberOfRows()).isEqualTo(2);
            assertThat(text(sheet, 0)).isEqualTo("선택");
            assertThat(text(sheet, 1)).isEqualTo("거래처: 가나\n모델: R1   12\n재질/색상: 14K/W   3.2\n큐빅\n급함");
            assertThat(sheet.getRow(1).getHeightInPoints()).isEqualTo(68);
            assertThat(sheet.getColumnWidth(0)).isEqualTo(36 * 256);
            assertThat(sheet.getMargin(PageMargin.LEFT)).isEqualTo(0.25);
        }
    }

    @Test
    @DisplayName("매장 전표는 CP949 파일도 읽는다")
    void store() throws IOException {
        try (Workbook workbook = open(export(service.preview("수리", STORE.getBytes(Charset.forName("MS949")))))) {
            Sheet sheet = workbook.getSheetAt(0);

            assertThat(text(sheet, 1)).isEqualTo("매장: 종로  접수일: 2026-01-05\n출고일: 2026-01-08\n제조번호: M7\n"
                    + "사이즈: 11\n재질/색상: 18K\n비고: 광택 / 루비");
            assertThat(sheet.getRow(1).getHeightInPoints()).isEqualTo(76);
        }
    }

    @Test
    @DisplayName("받아 둔 판매관리 파일로 만든다")
    void received() throws IOException {
        Files.writeString(directory.resolve(KhanExportType.SALE.getFileName()), CUSTOMER);

        assertThat(service.received(KhanExportType.SALE).cards()).hasSize(1);
    }

    @Test
    @DisplayName("기간으로 조회한 결과를 제목과 함께 보여준다")
    void search() {
        LocalDate from = LocalDate.of(2026, 1, 5);
        LocalDate to = LocalDate.of(2026, 1, 7);
        given(excelDownloadService.fetch(KhanExportType.REPAIR, from, to)).willReturn(STORE.getBytes(StandardCharsets.UTF_8));

        SlipPreview preview = service.search(KhanExportType.REPAIR, from, to);

        assertThat(preview.title()).isEqualTo("수리리스트 2026-01-05 ~ 2026-01-07");
        assertThat(preview.layout()).isEqualTo(SlipLayout.STORE);
    }

    @Test
    @DisplayName("변환할 수 없는 파일은 이유를 알린다")
    void rejected() {
        assertThatThrownBy(() -> service.received(KhanExportType.SALE)).isInstanceOf(SlipException.class);
        assertRejected("%PDF-1.4", "PDF");
        assertRejected("깨진 파일", "읽지 못했습니다");
        assertRejected("<table><tr><th>No</th></tr></table>", "전표 종류");
        assertRejected("<table><tr><th>거래처</th><th>모델</th></tr></table>", "내역이 없습니다");
    }

    private void assertRejected(String content, String message) {
        assertThatThrownBy(() -> service.preview("", content.getBytes(StandardCharsets.UTF_8)))
                .isInstanceOf(SlipException.class)
                .hasMessageContaining(message);
    }

    private byte[] export(SlipPreview preview) {
        return service.export(preview.layout(), preview.cards());
    }

    private Workbook open(byte[] content) throws IOException {
        return WorkbookFactory.create(new ByteArrayInputStream(content));
    }

    private String text(Sheet sheet, int row) {
        return sheet.getRow(row).getCell(0).getStringCellValue();
    }
}
