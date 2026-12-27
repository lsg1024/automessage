package excel.automessage.slip;

import java.util.List;

public record SlipPreview(String title, SlipLayout layout, List<String> cards) {
}
