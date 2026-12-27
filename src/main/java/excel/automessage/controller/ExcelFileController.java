package excel.automessage.controller;

import excel.automessage.scraping.ExcelDownloadService;
import excel.automessage.scraping.KhanExportType;
import excel.automessage.scraping.ScrapingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Slf4j
@Controller
@RequestMapping("/automessage/files")
@RequiredArgsConstructor
@ConditionalOnProperty(name = "scraping.enabled", havingValue = "true")
public class ExcelFileController {

    private final ExcelDownloadService excelDownloadService;

    @PostMapping("/{type}/refresh")
    public String refresh(@PathVariable("type") KhanExportType type, RedirectAttributes redirectAttributes) {
        try {
            int rows = excelDownloadService.download(type);
            redirectAttributes.addFlashAttribute("success", type.getLabel() + " 파일을 새로 받았습니다. (" + rows + "행)");
        } catch (ScrapingException e) {
            log.error("{} 수동 다운로드 실패", type.getLabel(), e);
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/automessage";
    }
}
