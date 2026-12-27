package excel.automessage.scraping.schedule;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import excel.automessage.scraping.KhanExportType;
import excel.automessage.scraping.ScrapingException;
import excel.automessage.service.file.ExcelFileStore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class DownloadScheduleStore {

    private static final String FILE_NAME = "download-schedule.json";

    private final ExcelFileStore fileStore;
    private final ObjectMapper objectMapper;

    public Map<KhanExportType, DownloadSchedule> load() {
        byte[] content = fileStore.read(FILE_NAME).orElse(null);
        if (content == null) {
            return new EnumMap<>(KhanExportType.class);
        }
        try {
            return objectMapper.readValue(content, new TypeReference<EnumMap<KhanExportType, DownloadSchedule>>() {
            });
        } catch (IOException e) {
            throw new ScrapingException("저장된 예약 설정을 읽지 못했습니다.", e);
        }
    }

    public void save(Map<KhanExportType, DownloadSchedule> schedules) {
        try {
            fileStore.replace(FILE_NAME, objectMapper.writeValueAsBytes(schedules));
        } catch (IOException e) {
            throw new ScrapingException("예약 설정을 저장하지 못했습니다.", e);
        }
    }
}
