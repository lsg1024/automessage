package excel.automessage.scraping;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "scraping.enabled", havingValue = "true")
public class ExcelDownloadScheduler {

    private final ExcelDownloadService excelDownloadService;

    @Scheduled(cron = "${scraping.order-cron:0 30 15 * * MON-FRI}", zone = "Asia/Seoul")
    public void downloadOrders() {
        run(KhanExportType.ORDER);
    }

    @Scheduled(cron = "${scraping.sale-cron:0 30 17 * * MON-FRI}", zone = "Asia/Seoul")
    public void downloadSales() {
        run(KhanExportType.SALE);
    }

    @Scheduled(cron = "${scraping.repair-cron:-}", zone = "Asia/Seoul")
    public void downloadRepairs() {
        run(KhanExportType.REPAIR);
    }

    private void run(KhanExportType type) {
        try {
            excelDownloadService.download(type);
        } catch (RuntimeException e) {
            log.error("{} 예약 다운로드 실패", type.getLabel(), e);
        }
    }
}
