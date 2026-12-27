package excel.automessage.dto.file;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ExcelFileStatusDTO {

    private final String type;
    private final String label;
    private final String receivedAt;
    private final boolean today;
    private final boolean failed;

}
