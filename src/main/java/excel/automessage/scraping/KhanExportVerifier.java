package excel.automessage.scraping;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Component
public class KhanExportVerifier {

    public int countRows(KhanExportType type, byte[] content) {
        Element table = Jsoup.parse(new String(content, StandardCharsets.UTF_8)).selectFirst("table");
        if (table == null) {
            throw new ScrapingException(type.getLabel() + " 표가 없는 응답을 받았습니다. 로그인 상태를 확인해주세요.");
        }

        List<String> headers = table.select("th").eachText();
        if (!headers.containsAll(type.getRequiredHeaders())) {
            throw new ScrapingException(type.getLabel() + " 표의 열 구성이 예상과 다릅니다.");
        }

        return table.select("tr:has(td)").size();
    }
}
