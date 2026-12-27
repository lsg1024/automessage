package excel.automessage.service.message.util;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("nhn-cloud-sms")
public record NhnCloudSmsProperties(
        @DefaultValue("https://sms.api.nhncloudservice.com") String baseUrl,
        @DefaultValue("") String appKey,
        @DefaultValue("") String secretKey,
        @DefaultValue("") String senderPhone) {

    public boolean isComplete() {
        return !appKey.isBlank() && !secretKey.isBlank() && !senderPhone.isBlank();
    }

    @Override
    public String toString() {
        return "NhnCloudSmsProperties[baseUrl=" + baseUrl + "]";
    }
}
