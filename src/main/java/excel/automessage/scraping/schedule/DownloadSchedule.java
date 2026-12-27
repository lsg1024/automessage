package excel.automessage.scraping.schedule;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Set;
import java.util.stream.Collectors;

public record DownloadSchedule(boolean enabled, LocalTime time, Set<DayOfWeek> days) {

    public String cron() {
        String weekdays = days.stream()
                .sorted()
                .map(day -> day.name().substring(0, 3))
                .collect(Collectors.joining(","));
        return "0 " + time.getMinute() + " " + time.getHour() + " * * " + weekdays;
    }
}
