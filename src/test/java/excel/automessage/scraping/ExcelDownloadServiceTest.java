package excel.automessage.scraping;

import excel.automessage.service.file.ExcelFileStore;
import excel.automessage.service.redis.ExcelRedisService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ExcelDownloadServiceTest {

    private static final String HEADER = "<table><tr><th>접수번호</th><th>제조사</th><th>접수일</th></tr>";

    @TempDir
    private Path directory;
    @Mock
    private KhanClient khanClient;
    @Mock
    private ExcelRedisService excelRedisService;

    private Path file;
    private ExcelDownloadService service;

    @BeforeEach
    void setUp() throws IOException {
        file = directory.resolve("주문리스트.xls");
        Files.writeString(file, "이전 파일");
        service = new ExcelDownloadService(khanClient, new KhanExportVerifier(),
                new ExcelFileStore(directory.toString()), excelRedisService);
    }

    @Test
    @DisplayName("정상 파일이면 교체하고 success 를 기록한다")
    void success() throws IOException {
        String html = HEADER + "<tr><td>1</td><td>A</td><td>2026-01-05</td></tr></table>";
        respondWith(html);

        assertThat(service.download(KhanExportType.ORDER)).isEqualTo(1);
        assertThat(Files.readString(file)).isEqualTo(html);
        verify(excelRedisService).saveUntilMidnight(eq("todayOrderFile"), eq("success"), any());
    }

    @Test
    @DisplayName("주문이 없는 날은 0행으로 저장한다")
    void noRows() {
        respondWith(HEADER + "</table>");

        assertThat(service.download(KhanExportType.ORDER)).isZero();
    }

    @Test
    @DisplayName("로그인 화면이 돌아오면 기존 파일을 지키고 실패를 기록한다")
    void loginPage() throws IOException {
        respondWith("<form><input name='user_id'></form>");

        assertThatThrownBy(() -> service.download(KhanExportType.ORDER)).isInstanceOf(ScrapingException.class);
        assertThat(Files.readString(file)).isEqualTo("이전 파일");
        verify(excelRedisService).saveUntilMidnight(eq("todayOrderFile"), startsWith("FAILED"), any());
    }

    @Test
    @DisplayName("Redis 장애가 다운로드를 막지 않는다")
    void redisDown() {
        respondWith(HEADER + "</table>");
        willThrow(new IllegalStateException("down")).given(excelRedisService).saveUntilMidnight(any(), any(), any());

        assertThat(service.download(KhanExportType.ORDER)).isZero();
    }

    @Test
    @DisplayName("내보내기 주소에 날짜가 두 번 들어간다")
    void exportPath() {
        for (KhanExportType type : KhanExportType.values()) {
            String path = type.pathFor(LocalDate.of(2026, 1, 5));

            assertThat(URI.create("https://example.com" + path).getRawQuery().split("2026-01-05", -1)).hasSize(3);
        }
    }

    @Test
    @DisplayName("수리 내보내기는 수리 접수만 조회한다")
    void repairPath() {
        String query = URI.create("https://example.com" + KhanExportType.REPAIR.pathFor(LocalDate.of(2026, 1, 5))).getQuery();

        assertThat(URLDecoder.decode(query, StandardCharsets.UTF_8))
                .contains("orders.order_type='수리'", "between '2026-01-05' and")
                .doesNotContain("주문");
    }

    private void respondWith(String html) {
        given(khanClient.download(eq(KhanExportType.ORDER), any())).willReturn(html.getBytes(StandardCharsets.UTF_8));
    }
}
