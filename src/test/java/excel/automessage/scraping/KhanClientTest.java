package excel.automessage.scraping;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class KhanClientTest {

    private static final LocalDate DATE = LocalDate.of(2026, 1, 5);

    private final List<String> calls = new CopyOnWriteArrayList<>();
    private HttpServer server;
    private String securityCodeCheck = "N";
    private String loginCheckBody = "";
    private int exportStatus = 200;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", this::handle);
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    @DisplayName("로그인한 세션으로 파일을 받고 로그아웃한다")
    void download() {
        byte[] content = client().download(KhanExportType.ORDER, DATE, DATE);

        assertThat(new String(content, StandardCharsets.UTF_8)).isEqualTo("export");
        assertThat(calls).anySatisfy(call -> assertThat(call)
                .startsWith("/zconfig/login.php")
                .contains("user_id=user", "password=pw", "server_time=123"));
        assertThat(calls).anySatisfy(call -> assertThat(call)
                .startsWith("/orders/excel_save.htm").contains("PHPSESSID=abc"));
        assertThat(calls.get(calls.size() - 1)).startsWith("/logout.php");
    }

    @Test
    @DisplayName("로그인이 거절되면 파일을 요청하지 않는다")
    void loginRefused() {
        loginCheckBody = "alert('fail');";

        assertThatThrownBy(() -> client().download(KhanExportType.ORDER, DATE, DATE))
                .isInstanceOf(ScrapingException.class).hasMessageContaining("거절");
        assertThat(calls).noneMatch(call -> call.startsWith("/orders/"));
    }

    @Test
    @DisplayName("보안코드를 요구하면 중단한다")
    void securityCode() {
        securityCodeCheck = "Y";

        assertThatThrownBy(() -> client().download(KhanExportType.SALE, DATE, DATE))
                .isInstanceOf(ScrapingException.class).hasMessageContaining("보안코드");
    }

    @Test
    @DisplayName("파일 응답이 200 이 아니면 실패한다")
    void exportError() {
        exportStatus = 500;

        assertThatThrownBy(() -> client().download(KhanExportType.SALE, DATE, DATE))
                .isInstanceOf(ScrapingException.class).hasMessageContaining("500");
    }

    private KhanClient client() {
        String baseUrl = "http://" + server.getAddress().getHostString() + ":" + server.getAddress().getPort();
        return new KhanClient(new KhanProperties(baseUrl, "user", "pw", Duration.ofSeconds(2), Duration.ofSeconds(2)));
    }

    private void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        calls.add(path + " " + body + " " + exchange.getRequestHeaders().getFirst("Cookie"));

        if (path.equals("/")) {
            exchange.getResponseHeaders().add("Set-Cookie", "PHPSESSID=abc; path=/; HttpOnly");
            respond(exchange, 200, "<form action='./zconfig/login.php'><input type='hidden' name='server_time' value='123'>"
                    + "<input type='hidden' name='security_code_check' value='" + securityCodeCheck + "'>"
                    + "<input name='user_id'></form><a href='/logout.php'>로그아웃</a>");
        } else if (path.contains("ajax_index_login_check")) {
            respond(exchange, 200, loginCheckBody);
        } else if (path.contains("excel_save")) {
            respond(exchange, exportStatus, "export");
        } else {
            respond(exchange, 200, "ok");
        }
    }

    private void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
        if (bytes.length > 0) exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
