package excel.automessage.service.redis;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.ZoneId;
import java.time.ZonedDateTime;

@Service
@RequiredArgsConstructor
public class ExcelRedisService {

    private final StringRedisTemplate redisTemplate;

    public String getTodayMessageFileStatus() {
        String key = "todayMessageFile";
        return redisTemplate.opsForValue().get(key);
    }

    public String getTodayOrderFileStatus() {
        String key = "todayOrderFile";
        return redisTemplate.opsForValue().get(key);
    }

    public String getStatus(String key) {
        return redisTemplate.opsForValue().get(key);
    }

    public void saveUntilMidnight(String key, String status, ZoneId zone) {
        ZonedDateTime now = ZonedDateTime.now(zone);
        ZonedDateTime midnight = now.toLocalDate().plusDays(1).atStartOfDay(zone);
        redisTemplate.opsForValue().set(key, status, Duration.between(now, midnight).plusSeconds(1));
    }

}
