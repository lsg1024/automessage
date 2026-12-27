package excel.automessage.scraping;

import excel.automessage.service.file.ExcelFileStore;
import excel.automessage.service.redis.ExcelRedisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.concurrent.locks.ReentrantLock;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExcelDownloadService {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final int MAX_MONTHS = 3;

    private final KhanClient khanClient;
    private final KhanExportVerifier verifier;
    private final ExcelFileStore fileStore;
    private final ExcelRedisService excelRedisService;
    private final ReentrantLock running = new ReentrantLock();

    public byte[] fetch(KhanExportType type, LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new ScrapingException("시작일이 종료일보다 늦습니다.");
        }
        if (from.plusMonths(MAX_MONTHS).isBefore(to)) {
            throw new ScrapingException("한 번에 " + MAX_MONTHS + "개월까지 조회할 수 있습니다.");
        }
        lock();
        try {
            byte[] content = khanClient.download(type, from, to);
            verifier.countRows(type, content);
            return content;
        } finally {
            running.unlock();
        }
    }

    public int download(KhanExportType type) {
        lock();
        try {
            LocalDate today = LocalDate.now(SEOUL);
            byte[] content = khanClient.download(type, today, today);
            int rows = verifier.countRows(type, content);
            fileStore.replace(type.getFileName(), content);
            recordStatus(type, "success");
            log.info("{} 다운로드 완료: {}행", type.getLabel(), rows);
            return rows;
        } catch (ScrapingException e) {
            recordStatus(type, "FAILED: " + e.getMessage());
            throw e;
        } finally {
            running.unlock();
        }
    }

    private void lock() {
        if (!running.tryLock()) {
            throw new ScrapingException("다른 파일을 받는 중입니다. 잠시 후 다시 시도해주세요.");
        }
    }

    private void recordStatus(KhanExportType type, String status) {
        try {
            excelRedisService.saveUntilMidnight(type.getStatusKey(), status, SEOUL);
        } catch (RuntimeException e) {
            log.warn("{} 다운로드 상태를 Redis 에 기록하지 못했습니다: {}", type.getLabel(), e.getMessage());
        }
    }
}
