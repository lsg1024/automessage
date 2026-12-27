package excel.automessage.controller;

import excel.automessage.scraping.KhanExportType;
import excel.automessage.scraping.ScrapingException;
import excel.automessage.slip.SlipException;
import excel.automessage.slip.SlipLayout;
import excel.automessage.slip.SlipPreview;
import excel.automessage.slip.SlipService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FilenameUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.MultiValueMap;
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
import java.util.function.Supplier;

@Slf4j
@Controller
@RequestMapping("/automessage/slips")
@RequiredArgsConstructor
public class SlipController {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final SlipService slipService;

    @Value("${scraping.enabled:false}")
    private boolean scrapingEnabled;

    @GetMapping
    public String form(Model model) {
        model.addAttribute("scrapingEnabled", scrapingEnabled);
        model.addAttribute("types", KhanExportType.values());
        model.addAttribute("today", LocalDate.now(SEOUL));
        return "slipForm/slipSearch";
    }

    @PostMapping("/search")
    public String search(@RequestParam("type") KhanExportType type,
                         @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                         @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                         Model model, RedirectAttributes redirectAttributes) {
        return show(() -> slipService.search(type, from, to), "/automessage/slips", model, redirectAttributes);
    }

    @GetMapping("/received/{type}")
    public String received(@PathVariable("type") KhanExportType type, Model model, RedirectAttributes redirectAttributes) {
        return show(() -> slipService.received(type), "/automessage", model, redirectAttributes);
    }

    @PostMapping
    public String upload(@RequestParam("file") MultipartFile file, Model model, RedirectAttributes redirectAttributes)
            throws IOException {
        byte[] content = file.getBytes();
        String title = FilenameUtils.getBaseName(file.getOriginalFilename());
        return show(() -> slipService.preview(title, content), "/automessage/slips", model, redirectAttributes);
    }

    @PostMapping("/excel")
    public Object excel(@RequestParam("layout") SlipLayout layout, @RequestParam MultiValueMap<String, String> form,
                        RedirectAttributes redirectAttributes) {
        try {
            byte[] content = slipService.export(layout, form.get("cards"));
            return ResponseEntity.ok()
                    .contentType(XLSX)
                    .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                            .filename("전표_" + LocalDate.now(SEOUL) + ".xlsx", StandardCharsets.UTF_8).build().toString())
                    .body(content);
        } catch (SlipException e) {
            return failed(e, "/automessage/slips", redirectAttributes);
        }
    }

    private String show(Supplier<SlipPreview> source, String failurePath, Model model, RedirectAttributes redirectAttributes) {
        try {
            model.addAttribute("preview", source.get());
            return "slipForm/slipPreview";
        } catch (SlipException | ScrapingException e) {
            return failed(e, failurePath, redirectAttributes);
        }
    }

    private String failed(RuntimeException e, String path, RedirectAttributes redirectAttributes) {
        log.warn("전표 처리 실패: {}", e.getMessage());
        redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        return "redirect:" + path;
    }
}
