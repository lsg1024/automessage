package excel.automessage.config;

import excel.automessage.service.message.util.NhnCloudSmsProperties;
import excel.automessage.service.message.util.NhnCloudSmsSender;
import excel.automessage.service.message.util.SmsSender;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
@ConditionalOnProperty(name = "sms.provider", havingValue = "nhn")
public class NhnCloudSmsConfig {

    @Bean
    public SmsSender nhnCloudSmsSender(NhnCloudSmsProperties properties, RestClient.Builder builder) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(10));

        return new NhnCloudSmsSender(properties, builder
                .baseUrl(properties.baseUrl())
                .requestFactory(requestFactory)
                .build());
    }
}
