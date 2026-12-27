package excel.automessage.slip;

import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

@Component
public class SlipSheetReader {

    private static final Charset KOREAN = Charset.forName("MS949");
    private static final List<String> TOTALS = List.of("합계", "소계", "총계");

    public SlipSheet read(byte[] content) {
        String raw = new String(content, StandardCharsets.ISO_8859_1);
        if (raw.startsWith("%PDF")) {
            throw new SlipException("PDF 파일입니다. 엑셀 형식으로 다시 저장해 주세요.");
        }

        String lower = raw.toLowerCase(Locale.ROOT);
        List<List<String>> lines = lower.contains("<table") || lower.contains("<html")
                ? htmlLines(content)
                : workbookLines(content);
        if (lines.isEmpty()) {
            throw new SlipException("파일에 표가 없습니다.");
        }

        List<String> headers = lines.get(0).stream()
                .map(header -> header.replaceAll("(?U)\\s+", ""))
                .toList();
        List<Map<String, String>> rows = lines.stream()
                .skip(1)
                .map(line -> toRow(headers, line))
                .filter(this::isRecord)
                .toList();
        return new SlipSheet(headers, rows);
    }

    private List<List<String>> htmlLines(byte[] content) {
        Element table = Jsoup.parse(decode(content)).selectFirst("table");
        if (table == null) {
            return List.of();
        }
        return table.select("tr").stream()
                .map(line -> line.children().stream().map(Element::wholeText).map(this::clean).toList())
                .toList();
    }

    private List<List<String>> workbookLines(byte[] content) {
        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(content))) {
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter(Locale.KOREA);
            List<List<String>> lines = new ArrayList<>();
            for (Row row : sheet) {
                List<String> line = new ArrayList<>();
                for (int column = 0; column < row.getLastCellNum(); column++) {
                    line.add(clean(formatter.formatCellValue(row.getCell(column))));
                }
                lines.add(line);
            }
            return lines;
        } catch (IOException | RuntimeException e) {
            throw new SlipException("엑셀 파일을 읽지 못했습니다.", e);
        }
    }

    private Map<String, String> toRow(List<String> headers, List<String> line) {
        Map<String, String> row = new LinkedHashMap<>();
        for (int column = 0; column < headers.size(); column++) {
            row.put(headers.get(column), column < line.size() ? line.get(column) : "");
        }
        return row;
    }

    private boolean isRecord(Map<String, String> row) {
        String number = row.getOrDefault("No", "");
        String receipt = row.getOrDefault("접수번호", "");
        return !(number.isEmpty() && receipt.isEmpty()) && TOTALS.stream().noneMatch(number::contains);
    }

    private String decode(byte[] content) {
        return Stream.of(StandardCharsets.UTF_8, KOREAN)
                .map(charset -> decodeStrictly(content, charset))
                .filter(text -> text != null)
                .findFirst()
                .orElseGet(() -> new String(content, KOREAN));
    }

    private String decodeStrictly(byte[] content, Charset charset) {
        try {
            return charset.newDecoder().decode(ByteBuffer.wrap(content)).toString();
        } catch (CharacterCodingException e) {
            return null;
        }
    }

    private String clean(String text) {
        return Normalizer.normalize(text.replaceAll("(?U)^\\s+|\\s+$", ""), Normalizer.Form.NFC);
    }
}
