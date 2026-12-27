package excel.automessage.controller;

import excel.automessage.scraping.KhanExportType;
import excel.automessage.service.file.ExcelFileStatusService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@Slf4j
@RequiredArgsConstructor
public class HomeController {

    private final ExcelFileStatusService excelFileStatusService;

    @Value("${scraping.enabled:false}")
    private boolean scrapingEnabled;

    // 홈 화면
    @GetMapping("/automessage")
    public String mainPage(Model model, HttpSession session) {
        log.info("mainPage controller");

        String message = (String) session.getAttribute("loginSuccess");
        if (message != null) {
            model.addAttribute("success", message);
            session.removeAttribute("loginSuccess");
        }

        model.addAttribute("saleFile", excelFileStatusService.status(KhanExportType.SALE));
        model.addAttribute("orderFile", excelFileStatusService.status(KhanExportType.ORDER));
        model.addAttribute("repairFile", excelFileStatusService.status(KhanExportType.REPAIR));
        model.addAttribute("scrapingEnabled", scrapingEnabled);

        return "home";
    }

    @GetMapping("/loginSuccess")
    public String loginSuccess(HttpSession httpSession) {
        httpSession.setAttribute("loginSuccess", "로그인 성공");
        return "redirect:/automessage";
    }

}
