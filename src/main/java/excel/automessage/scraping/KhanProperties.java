package excel.automessage.scraping;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

@ConfigurationProperties("khan")
public record KhanProperties(
        @DefaultValue("https://khan.goldpen.co.kr") String baseUrl,
        @DefaultValue("") String userId,
        @DefaultValue("") String password,
        @DefaultValue("10s") Duration connectTimeout,
        @DefaultValue("60s") Duration readTimeout) {

    public boolean hasCredentials() {
        return !userId.isBlank() && !password.isBlank();
    }

    @Override
    public String toString() {
        return "KhanProperties[baseUrl=" + baseUrl + "]";
    }
}
