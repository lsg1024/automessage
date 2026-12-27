package excel.automessage.slip;

import java.util.List;
import java.util.Map;

public record SlipSheet(List<String> headers, List<Map<String, String>> rows) {
}
