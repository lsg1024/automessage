package excel.automessage.controller;

import excel.automessage.scraping.KhanExportType;
import excel.automessage.scraping.ScrapingException;
import excel.automessage.scraping.schedule.DownloadSchedule;
import excel.automessage.scraping.schedule.DownloadScheduleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Set;

@Slf4j
@Controller
@RequestMapping("/automessage/schedules")
@RequiredArgsConstructor
@ConditionalOnProperty(name = "scraping.enabled", havingValue = "true")
public class DownloadScheduleController {

    private final DownloadScheduleService downloadScheduleService;

    @GetMapping
    public String schedules(Model model, RedirectAttributes redirectAttributes) {
        try {
            model.addAttribute("schedules", downloadScheduleService.schedules());
        } catch (ScrapingException e) {
            log.error("예약 설정 조회 실패", e);
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/automessage";
        }
        model.addAttribute("weekdays", DayOfWeek.values());
        return "scheduleForm/scheduleList";
    }

    @PostMapping("/{type}")
    public String change(@PathVariable("type") KhanExportType type,
                         @RequestParam(name = "enabled", defaultValue = "false") boolean enabled,
                         @RequestParam("time") @DateTimeFormat(pattern = "HH:mm") LocalTime time,
                         @RequestParam(name = "days", required = false) Set<DayOfWeek> days,
                         RedirectAttributes redirectAttributes) {
        try {
            downloadScheduleService.change(type, new DownloadSchedule(enabled, time, days == null ? Set.of() : days));
            redirectAttributes.addFlashAttribute("success", type.getLabel() + " 받는 시각을 저장했습니다.");
        } catch (ScrapingException e) {
            log.warn("{} 예약 변경 실패: {}", type.getLabel(), e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/automessage/schedules";
    }
}
