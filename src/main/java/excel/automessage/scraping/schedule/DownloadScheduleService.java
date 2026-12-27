package excel.automessage.scraping.schedule;

import excel.automessage.scraping.ExcelDownloadService;
import excel.automessage.scraping.KhanExportType;
import excel.automessage.scraping.ScrapingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.support.CronTrigger;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ScheduledFuture;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "scraping.enabled", havingValue = "true")
public class DownloadScheduleService {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final Set<DayOfWeek> WEEKDAYS = EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY);
    private static final Map<KhanExportType, DownloadSchedule> DEFAULTS = Map.of(
            KhanExportType.ORDER, new DownloadSchedule(true, LocalTime.of(15, 30), WEEKDAYS),
            KhanExportType.SALE, new DownloadSchedule(true, LocalTime.of(17, 30), WEEKDAYS),
            KhanExportType.REPAIR, new DownloadSchedule(false, LocalTime.of(18, 0), WEEKDAYS));

    private final DownloadScheduleStore store;
    private final ExcelDownloadService excelDownloadService;
    private final TaskScheduler taskScheduler;
    private final Map<KhanExportType, ScheduledFuture<?>> reservations = new EnumMap<>(KhanExportType.class);

    @EventListener(ApplicationReadyEvent.class)
    public synchronized void start() {
        try {
            schedules().forEach(this::reserve);
        } catch (ScrapingException e) {
            log.error("예약 설정을 읽지 못해 자동 받기를 시작하지 않았습니다.", e);
        }
    }

    public Map<KhanExportType, DownloadSchedule> schedules() {
        Map<KhanExportType, DownloadSchedule> schedules = new EnumMap<>(DEFAULTS);
        schedules.putAll(store.load());
        return schedules;
    }

    public synchronized void change(KhanExportType type, DownloadSchedule schedule) {
        if (schedule.days().isEmpty()) {
            throw new ScrapingException("요일을 하나 이상 골라주세요.");
        }
        Map<KhanExportType, DownloadSchedule> schedules = schedules();
        schedules.put(type, schedule);
        store.save(schedules);
        reserve(type, schedule);
        log.info("{} 예약 변경: {}", type.getLabel(), schedule);
    }

    private void reserve(KhanExportType type, DownloadSchedule schedule) {
        ScheduledFuture<?> previous = reservations.remove(type);
        if (previous != null) {
            previous.cancel(false);
        }
        if (schedule.enabled()) {
            reservations.put(type, taskScheduler.schedule(() -> download(type), new CronTrigger(schedule.cron(), SEOUL)));
        }
    }

    private void download(KhanExportType type) {
        try {
            excelDownloadService.download(type);
        } catch (RuntimeException e) {
            log.error("{} 예약 다운로드 실패", type.getLabel(), e);
        }
    }
}
