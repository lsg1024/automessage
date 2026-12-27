package excel.automessage.scraping;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class KhanClient {

    private static final String LOGIN_CHECK_PATH = "/zconfig/ajax_index_login_check.php";
    private static final String LOGIN_PATH = "/zconfig/login.php";
    private static final String USER_AGENT = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) "
            + "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/117.0.0.0 Safari/537.36";

    private final KhanProperties properties;

    public byte[] download(KhanExportType type, LocalDate from, LocalDate to) {
        if (!properties.hasCredentials()) {
            throw new ScrapingException("거래처 사이트 계정이 설정되지 않았습니다.");
        }

        HttpClient session = HttpClient.newBuilder()
                .cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(properties.connectTimeout())
                .build();

        login(session);
        try {
            return send(session, request(type.pathFor(from, to)).GET().build());
        } finally {
            logout(session);
        }
    }

    private void login(HttpClient session) {
        Element form = page(session).selectFirst("form:has(input[name=user_id])");
        if (form == null) {
            throw new ScrapingException("로그인 화면에서 입력 폼을 찾지 못했습니다.");
        }

        String securityCodeCheck = form.select("input[name=security_code_check]").val();
        if ("Y".equals(securityCodeCheck)) {
            throw new ScrapingException("거래처 사이트에서 보안코드를 요구합니다.");
        }

        Map<String, String> check = new LinkedHashMap<>();
        check.put("user_id", properties.userId());
        check.put("password", properties.password());
        check.put("security_code", "");
        check.put("security_code_check", securityCodeCheck);

        if (!text(post(session, LOGIN_CHECK_PATH, check)).isBlank()) {
            throw new ScrapingException("거래처 사이트 로그인이 거절되었습니다.");
        }

        Map<String, String> fields = new LinkedHashMap<>();
        form.select("input[type=hidden][name]").forEach(input -> fields.put(input.attr("name"), input.val()));
        fields.put("user_id", properties.userId());
        fields.put("password", properties.password());
        post(session, LOGIN_PATH, fields);
    }

    private void logout(HttpClient session) {
        try {
            String href = page(session).select("a:contains(로그아웃)").stream()
                    .map(link -> link.absUrl("href"))
                    .filter(url -> url.startsWith(properties.baseUrl() + "/"))
                    .findFirst()
                    .orElse(null);
            if (href == null) {
                log.warn("거래처 사이트 로그아웃 링크를 찾지 못했습니다.");
                return;
            }
            send(session, builder(URI.create(href)).GET().build());
        } catch (RuntimeException e) {
            log.warn("거래처 사이트 로그아웃 실패: {}", e.getMessage());
        }
    }

    private Document page(HttpClient session) {
        return Jsoup.parse(text(send(session, request("/").GET().build())), properties.baseUrl() + "/");
    }

    private byte[] post(HttpClient session, String path, Map<String, String> fields) {
        String body = fields.entrySet().stream()
                .map(field -> encode(field.getKey()) + "=" + encode(field.getValue()))
                .collect(Collectors.joining("&"));

        return send(session, request(path)
                .header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                .header("Referer", properties.baseUrl() + "/")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build());
    }

    private byte[] send(HttpClient session, HttpRequest request) {
        try {
            HttpResponse<byte[]> response = session.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() != 200) {
                throw new ScrapingException("거래처 사이트 응답 오류 " + response.statusCode()
                        + " (" + request.uri().getPath() + ")");
            }
            return response.body();
        } catch (IOException e) {
            throw new ScrapingException("거래처 사이트에 연결하지 못했습니다 (" + request.uri().getPath() + ")", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ScrapingException("다운로드가 중단되었습니다.", e);
        }
    }

    private HttpRequest.Builder request(String path) {
        return builder(URI.create(properties.baseUrl() + path));
    }

    private HttpRequest.Builder builder(URI uri) {
        return HttpRequest.newBuilder(uri)
                .timeout(properties.readTimeout())
                .header("User-Agent", USER_AGENT);
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private String text(byte[] body) {
        return new String(body, StandardCharsets.UTF_8);
    }
}
