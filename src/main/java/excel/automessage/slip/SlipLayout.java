package excel.automessage.slip;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Getter
@RequiredArgsConstructor
public enum SlipLayout {

    CUSTOMER(List.of("거래처", "모델"), 68) {
        @Override
        public String format(Map<String, String> row) {
            return String.join("\n",
                    "거래처: " + value(row, "거래처"),
                    ("모델: " + value(row, "모델") + "   " + value(row, "사이즈")).stripTrailing(),
                    ("재질/색상: " + joined(row, "/", "재질", "색상") + "   " + value(row, "금중량")).stripTrailing(),
                    value(row, "중심스톤"),
                    value(row, "기타설명"));
        }
    },

    STORE(List.of("매장", "제조번호"), 76) {
        @Override
        public String format(Map<String, String> row) {
            return String.join("\n",
                    "매장: " + value(row, "매장") + "  접수일: " + value(row, "접수일"),
                    "출고일: " + value(row, "출고일"),
                    "제조번호: " + value(row, "제조번호"),
                    "사이즈: " + value(row, "사이즈"),
                    "재질/색상: " + joined(row, "/", "재질", "색상"),
                    "비고: " + joined(row, " / ", "비고", "중심스톤"));
        }
    };

    private final List<String> requiredHeaders;
    private final float rowHeight;

    public abstract String format(Map<String, String> row);

    public static SlipLayout of(Collection<String> headers) {
        List<SlipLayout> matched = Arrays.stream(values())
                .filter(layout -> headers.containsAll(layout.requiredHeaders))
                .toList();
        if (matched.size() != 1) {
            String expected = Arrays.stream(values())
                    .map(layout -> String.join("·", layout.requiredHeaders))
                    .collect(Collectors.joining(" 또는 "));
            throw new SlipException("전표 종류를 알 수 없는 파일입니다. " + expected + " 중 한 가지 열 구성이어야 합니다.");
        }
        return matched.get(0);
    }

    private static String value(Map<String, String> row, String header) {
        return row.getOrDefault(header, "");
    }

    private static String joined(Map<String, String> row, String delimiter, String... headers) {
        return Stream.of(headers)
                .map(header -> value(row, header))
                .filter(text -> !text.isEmpty())
                .collect(Collectors.joining(delimiter));
    }
}
