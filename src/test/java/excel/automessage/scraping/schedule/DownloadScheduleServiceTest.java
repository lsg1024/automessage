package excel.automessage.scraping.schedule;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import excel.automessage.scraping.ExcelDownloadService;
import excel.automessage.scraping.KhanExportType;
import excel.automessage.scraping.ScrapingException;
import excel.automessage.service.file.ExcelFileStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.Trigger;
import org.springframework.scheduling.support.CronTrigger;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Set;
import java.util.concurrent.ScheduledFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class DownloadScheduleServiceTest {

    private static final DownloadSchedule SATURDAY =
            new DownloadSchedule(true, LocalTime.of(9, 5), Set.of(DayOfWeek.SATURDAY, DayOfWeek.MONDAY));

    @TempDir
    private Path directory;
    private final ObjectMapper objectMapper = JsonMapper.builder().findAndAddModules().build();
    private final ExcelDownloadService excelDownloadService = mock(ExcelDownloadService.class);
    private final TaskScheduler taskScheduler = mock(TaskScheduler.class);
    private final ScheduledFuture<?> reservation = mock(ScheduledFuture.class);
    private DownloadScheduleService service;

    @BeforeEach
    void setUp() {
        doReturn(reservation).when(taskScheduler).schedule(any(Runnable.class), any(Trigger.class));
        service = create();
    }

    @Test
    @DisplayName("처음에는 주문과 판매만 예약한다")
    void defaults() {
        service.start();

        verify(taskScheduler, times(2)).schedule(any(Runnable.class), any(Trigger.class));
    }

    @Test
    @DisplayName("바꾼 시각은 바로 예약되고 재시작 뒤에도 남는다")
    void change() {
        service.change(KhanExportType.REPAIR, SATURDAY);

        ArgumentCaptor<Runnable> task = ArgumentCaptor.forClass(Runnable.class);
        ArgumentCaptor<Trigger> trigger = ArgumentCaptor.forClass(Trigger.class);
        verify(taskScheduler).schedule(task.capture(), trigger.capture());
        assertThat(((CronTrigger) trigger.getValue()).getExpression()).isEqualTo("0 5 9 * * MON,SAT");
        task.getValue().run();
        verify(excelDownloadService).download(KhanExportType.REPAIR);
        assertThat(create().schedules()).containsEntry(KhanExportType.REPAIR, SATURDAY).hasSize(3);
    }

    @Test
    @DisplayName("끄면 이전 예약을 취소한다")
    void turnOff() {
        service.change(KhanExportType.SALE, SATURDAY);
        service.change(KhanExportType.SALE, new DownloadSchedule(false, SATURDAY.time(), SATURDAY.days()));

        verify(reservation).cancel(false);
        verify(taskScheduler, times(1)).schedule(any(Runnable.class), any(Trigger.class));
    }

    @Test
    @DisplayName("요일이 없으면 저장하지 않는다")
    void noDays() {
        assertThatThrownBy(() -> service.change(KhanExportType.SALE, new DownloadSchedule(true, LocalTime.NOON, Set.of())))
                .isInstanceOf(ScrapingException.class);
        verifyNoInteractions(taskScheduler);
    }

    @Test
    @DisplayName("설정 파일이 깨져도 앱은 뜬다")
    void broken() throws Exception {
        Files.writeString(directory.resolve("download-schedule.json"), "{");

        service.start();

        verifyNoInteractions(taskScheduler);
    }

    private DownloadScheduleService create() {
        DownloadScheduleStore store = new DownloadScheduleStore(new ExcelFileStore(directory.toString()), objectMapper);
        return new DownloadScheduleService(store, excelDownloadService, taskScheduler);
    }
}
