package excel.automessage.controller;

import excel.automessage.scraping.KhanExportType;
import excel.automessage.scraping.ScrapingException;
import excel.automessage.slip.SlipException;
import excel.automessage.slip.SlipService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FilenameUtils;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;

@Slf4j
@Controller
@RequestMapping("/automessage/slips")
@RequiredArgsConstructor
public class SlipController {

    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final SlipService slipService;

    @GetMapping
    public String uploadForm() {
        return "slipForm/slipUpload";
    }

    @PostMapping
    public Object convert(@RequestParam("file") MultipartFile file, RedirectAttributes redirectAttributes)
            throws IOException {
        if (file.isEmpty()) {
            return failed("파일을 선택해주세요.", "/automessage/slips", redirectAttributes);
        }
        try {
            String name = FilenameUtils.getBaseName(file.getOriginalFilename()) + "_변환.xlsx";
            return download(name, slipService.convert(file.getBytes()));
        } catch (SlipException e) {
            log.warn("전표 업로드 변환 실패: {}", e.getMessage());
            return failed(e.getMessage(), "/automessage/slips", redirectAttributes);
        }
    }

    @GetMapping("/received/{type}")
    public Object received(@PathVariable("type") KhanExportType type, RedirectAttributes redirectAttributes) {
        try {
            String name = type.getLabel() + " 전표_" + LocalDate.now(ZoneId.of("Asia/Seoul")) + ".xlsx";
            return download(name, slipService.convertReceived(type));
        } catch (SlipException | ScrapingException e) {
            log.warn("{} 전표 변환 실패: {}", type.getLabel(), e.getMessage());
            return failed(e.getMessage(), "/automessage", redirectAttributes);
        }
    }

    private String failed(String message, String path, RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("errorMessage", message);
        return "redirect:" + path;
    }

    private ResponseEntity<byte[]> download(String fileName, byte[] content) {
        return ResponseEntity.ok()
                .contentType(XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(fileName, StandardCharsets.UTF_8).build().toString())
                .body(content);
    }
}
