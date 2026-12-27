package excel.automessage.service.file;

import excel.automessage.dto.file.ExcelFileStatusDTO;
import excel.automessage.scraping.KhanExportType;
import excel.automessage.service.redis.ExcelRedisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExcelFileStatusService {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("M월 d일 HH:mm");

    private final ExcelFileStore fileStore;
    private final ExcelRedisService excelRedisService;

    public ExcelFileStatusDTO status(KhanExportType type) {
        ZonedDateTime received = fileStore.lastModified(type.getFileName())
                .map(instant -> instant.atZone(SEOUL))
                .orElse(null);
        boolean today = received != null && received.toLocalDate().equals(LocalDate.now(SEOUL));

        return new ExcelFileStatusDTO(
                type.name(),
                type.getLabel(),
                received == null ? null : received.format(today ? TIME : DATE_TIME),
                today,
                lastDownloadFailed(type));
    }

    private boolean lastDownloadFailed(KhanExportType type) {
        try {
            String status = excelRedisService.getStatus(type.getStatusKey());
            return status != null && status.startsWith("FAILED");
        } catch (RuntimeException e) {
            log.warn("{} 다운로드 상태를 Redis 에서 읽지 못했습니다: {}", type.getLabel(), e.getMessage());
            return false;
        }
    }
}
