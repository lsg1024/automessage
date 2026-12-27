package excel.automessage.controller;

import excel.automessage.BaseTest;
import excel.automessage.scraping.KhanClient;
import excel.automessage.scraping.KhanExportType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;

import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@WithMockUser
@TestPropertySource(properties = "scraping.enabled=true")
class SlipPageTest extends BaseTest {

    private static final String REPAIR = "<table><tr><th>No</th><th>접수번호</th><th>매장</th><th>제조사</th><th>제조번호</th>"
            + "<th>접수일</th></tr><tr><td>1</td><td>J1</td><td>종로</td><td>A</td><td>M7</td><td>2026-01-05</td></tr></table>";

    @TempDir
    private static Path directory;
    @Autowired
    private MockMvc mockMvc;
    @MockBean
    private KhanClient khanClient;

    @DynamicPropertySource
    static void filePath(DynamicPropertyRegistry registry) {
        registry.add("FILE_PATH", directory::toString);
    }

    @Test
    @DisplayName("홈, 전표, 예약 화면이 열린다")
    void pages() throws Exception {
        mockMvc.perform(get("/automessage")).andExpect(status().isOk()).andExpect(content().string(containsString("수리 전표")));
        mockMvc.perform(get("/automessage/slips")).andExpect(status().isOk()).andExpect(content().string(containsString("날짜로 조회")));
        mockMvc.perform(get("/automessage/schedules")).andExpect(status().isOk()).andExpect(content().string(containsString("value=\"15:30\"")));
    }

    @Test
    @DisplayName("날짜로 조회하면 고를 수 있는 전표가 나온다")
    void search() throws Exception {
        given(khanClient.download(KhanExportType.REPAIR, LocalDate.of(2026, 1, 5), LocalDate.of(2026, 1, 7)))
                .willReturn(REPAIR.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(post("/automessage/slips/search").with(csrf())
                        .param("type", "REPAIR").param("from", "2026-01-05").param("to", "2026-01-07"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("제조번호: M7")))
                .andExpect(content().string(containsString("name=\"cards\"")));
    }

    @Test
    @DisplayName("올린 파일도 미리 보고, 읽을 수 없으면 이유를 알린다")
    void upload() throws Exception {
        mockMvc.perform(multipart("/automessage/slips")
                        .file(new MockMultipartFile("file", "수리.xls", null, REPAIR.getBytes(StandardCharsets.UTF_8))).with(csrf()))
                .andExpect(status().isOk()).andExpect(content().string(containsString("매장: 종로")));
        mockMvc.perform(multipart("/automessage/slips").file(new MockMultipartFile("file", new byte[0])).with(csrf()))
                .andExpect(redirectedUrl("/automessage/slips")).andExpect(flash().attributeExists("errorMessage"));
    }

    @Test
    @DisplayName("쉼표가 든 전표 한 장도 나뉘지 않고 엑셀이 된다")
    void excel() throws Exception {
        byte[] file = mockMvc.perform(post("/automessage/slips/excel").with(csrf())
                        .param("layout", "STORE").param("cards", "매장: 가,나\r\n비고: 없음"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();

        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(file))) {
            assertThat(workbook.getSheetAt(0).getPhysicalNumberOfRows()).isEqualTo(2);
            assertThat(workbook.getSheetAt(0).getRow(1).getCell(0).getStringCellValue()).isEqualTo("매장: 가,나\n비고: 없음");
        }
    }

    @Test
    @DisplayName("예약 시각을 바꾸면 화면에 반영된다")
    void schedule() throws Exception {
        mockMvc.perform(post("/automessage/schedules/REPAIR").with(csrf())
                        .param("enabled", "true").param("time", "09:05").param("days", "MONDAY", "SATURDAY"))
                .andExpect(redirectedUrl("/automessage/schedules")).andExpect(flash().attributeExists("success"));
        mockMvc.perform(get("/automessage/schedules")).andExpect(content().string(containsString("value=\"09:05\"")));
    }
}
