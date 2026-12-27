package excel.automessage.service.message.util;

import excel.automessage.dto.message.MessageDTO;
import excel.automessage.dto.message.MessageResponseDTO;
import org.springframework.http.MediaType;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.nio.charset.Charset;
import java.time.LocalDateTime;
import java.util.List;

public class NhnCloudSmsSender implements SmsSender {

    private static final int SMS_MAX_BYTES = 90;
    private static final Charset EUC_KR = Charset.forName("EUC-KR");

    private final NhnCloudSmsProperties properties;
    private final RestClient restClient;

    public NhnCloudSmsSender(NhnCloudSmsProperties properties, RestClient restClient) {
        if (!properties.isComplete()) {
            throw new IllegalStateException(
                    "sms.provider=nhn 이면 NHN_SMS_APP_KEY, NHN_SMS_SECRET_KEY, NHN_SMS_SENDER_PHONE 이 모두 필요합니다.");
        }
        this.properties = properties;
        this.restClient = restClient;
    }

    @Override
    public MessageResponseDTO send(MessageDTO message) {
        String body = message.getContent().replace("\r\n", "\n");
        validate(body);

        SendResponse response = request(new SendRequest(
                body, properties.senderPhone(), List.of(new Recipient(message.getTo()))));

        return MessageResponseDTO.builder()
                .requestId(response.body().data().requestId())
                .requestTime(LocalDateTime.now())
                .statusCode(response.body().data().statusCode())
                .statusName("success")
                .build();
    }

    private void validate(String body) {
        if (!EUC_KR.newEncoder().canEncode(body)) {
            throw new SmsSendException("문자로 보낼 수 없는 글자(이모지 등)가 있습니다.");
        }
        int bytes = body.getBytes(EUC_KR).length;
        if (bytes > SMS_MAX_BYTES) {
            throw new SmsSendException("문자 내용이 " + SMS_MAX_BYTES + "바이트를 넘습니다. (현재 " + bytes + "바이트)");
        }
    }

    private SendResponse request(SendRequest request) {
        SendResponse response;
        try {
            response = restClient.post()
                    .uri("/sms/v3.0/appKeys/{appKey}/sender/sms", properties.appKey())
                    .header("X-Secret-Key", properties.secretKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(SendResponse.class);
        } catch (RestClientResponseException e) {
            throw new SmsSendException("NHN Cloud 응답 오류 " + e.getStatusCode().value());
        } catch (ResourceAccessException e) {
            throw new SmsSendException("NHN Cloud 응답을 받지 못했습니다. 콘솔에서 발송 여부를 확인한 뒤 다시 보내주세요.");
        } catch (RestClientException e) {
            throw new SmsSendException("NHN Cloud 응답을 해석하지 못했습니다.");
        }
        verify(response);
        return response;
    }

    private void verify(SendResponse response) {
        if (response == null || response.header() == null) {
            throw new SmsSendException("NHN Cloud 응답이 비어 있습니다.");
        }
        if (!response.header().isSuccessful()) {
            throw new SmsSendException("NHN Cloud 발송 거절 [" + response.header().resultCode() + "] "
                    + response.header().resultMessage());
        }
        if (response.body() == null || response.body().data() == null) {
            throw new SmsSendException("NHN Cloud 응답에 발송 결과가 없습니다.");
        }

        List<SendResult> results = response.body().data().sendResultList();
        if (results == null) return;

        results.stream()
                .filter(result -> result.resultCode() != null && result.resultCode() != 0)
                .findFirst()
                .ifPresent(result -> {
                    throw new SmsSendException("NHN Cloud 수신자 오류 [" + result.resultCode() + "] "
                            + result.resultMessage());
                });
    }

    record SendRequest(String body, String sendNo, List<Recipient> recipientList) {
    }

    record Recipient(String recipientNo) {
    }

    record SendResponse(Header header, Body body) {
    }

    record Header(boolean isSuccessful, int resultCode, String resultMessage) {
    }

    record Body(Data data) {
    }

    record Data(String requestId, String statusCode, List<SendResult> sendResultList) {
    }

    record SendResult(String recipientNo, Integer resultCode, String resultMessage) {
    }
}
