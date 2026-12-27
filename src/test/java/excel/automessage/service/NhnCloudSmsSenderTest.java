package excel.automessage.service;

import excel.automessage.dto.message.MessageDTO;
import excel.automessage.service.message.util.NhnCloudSmsProperties;
import excel.automessage.service.message.util.NhnCloudSmsSender;
import excel.automessage.service.message.util.SmsSendException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class NhnCloudSmsSenderTest {

    private static final String BASE_URL = "https://sms.test";

    private MockRestServiceServer server;
    private NhnCloudSmsSender sender;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        server = MockRestServiceServer.bindTo(builder).build();
        sender = new NhnCloudSmsSender(new NhnCloudSmsProperties(BASE_URL, "app-key", "secret", "0212345678"), builder.build());
    }

    @Test
    @DisplayName("규격에 맞게 요청하고 요청 번호를 돌려준다")
    void success() {
        server.expect(requestTo(BASE_URL + "/sms/v3.0/appKeys/app-key/sender/sms"))
                .andExpect(header("X-Secret-Key", "secret"))
                .andExpect(content().json("{\"body\":\"가\\n나\",\"sendNo\":\"0212345678\","
                        + "\"recipientList\":[{\"recipientNo\":\"01000000000\"}]}", true))
                .andRespond(withSuccess(response(true, 0, 0), MediaType.APPLICATION_JSON));

        assertThat(sender.send(message("가\r\n나")).getRequestId()).isEqualTo("req-1");
        server.verify();
    }

    @Test
    @DisplayName("요청 거절과 수신자 오류를 실패로 처리한다")
    void rejected() {
        server.expect(requestTo(BASE_URL + "/sms/v3.0/appKeys/app-key/sender/sms"))
                .andRespond(withSuccess(response(false, -2312, 0), MediaType.APPLICATION_JSON));
        assertThatThrownBy(() -> sender.send(message("가"))).isInstanceOf(SmsSendException.class).hasMessageContaining("-2312");

        server.reset();
        server.expect(requestTo(BASE_URL + "/sms/v3.0/appKeys/app-key/sender/sms"))
                .andRespond(withSuccess(response(true, 0, -2019), MediaType.APPLICATION_JSON));
        assertThatThrownBy(() -> sender.send(message("가"))).isInstanceOf(SmsSendException.class).hasMessageContaining("-2019");
    }

    @Test
    @DisplayName("서버 오류 메시지에 앱키가 들어가지 않는다")
    void serverError() {
        server.expect(requestTo(BASE_URL + "/sms/v3.0/appKeys/app-key/sender/sms")).andRespond(withServerError());

        assertThatThrownBy(() -> sender.send(message("가")))
                .isInstanceOf(SmsSendException.class).hasMessageContaining("500").hasMessageNotContaining("app-key");
    }

    @Test
    @DisplayName("90바이트 초과와 이모지는 보내지 않는다")
    void invalidBody() {
        assertThatThrownBy(() -> sender.send(message("가".repeat(46)))).hasMessageContaining("90바이트");
        assertThatThrownBy(() -> sender.send(message("출고😀"))).hasMessageContaining("이모지");
        server.verify();
    }

    @Test
    @DisplayName("키가 비어 있으면 만들 수 없다")
    void missingKeys() {
        assertThatThrownBy(() -> new NhnCloudSmsSender(new NhnCloudSmsProperties(BASE_URL, "", "", ""), RestClient.create()))
                .isInstanceOf(IllegalStateException.class);
    }

    private MessageDTO message(String content) {
        return MessageDTO.builder().to("01000000000").content(content).build();
    }

    private String response(boolean successful, int code, int recipientCode) {
        return "{\"header\":{\"isSuccessful\":" + successful + ",\"resultCode\":" + code + ",\"resultMessage\":\"m\"},"
                + "\"body\":{\"data\":{\"requestId\":\"req-1\",\"statusCode\":\"2\",\"sendResultList\":"
                + "[{\"recipientNo\":\"01000000000\",\"resultCode\":" + recipientCode + ",\"resultMessage\":\"r\"}]}}}";
    }
}
