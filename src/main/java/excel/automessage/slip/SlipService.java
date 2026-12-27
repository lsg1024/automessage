package excel.automessage.slip;

import excel.automessage.scraping.ExcelDownloadService;
import excel.automessage.scraping.KhanExportType;
import excel.automessage.service.file.ExcelFileStore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SlipService {

    private final SlipSheetReader reader;
    private final SlipWorkbookWriter writer;
    private final ExcelFileStore fileStore;
    private final ExcelDownloadService excelDownloadService;

    public SlipPreview received(KhanExportType type) {
        byte[] content = fileStore.read(type.getFileName())
                .orElseThrow(() -> new SlipException("받아 둔 " + type.getLabel() + " 파일이 없습니다."));
        return preview(type.getLabel(), content);
    }

    public SlipPreview search(KhanExportType type, LocalDate from, LocalDate to) {
        String period = from.equals(to) ? from.toString() : from + " ~ " + to;
        return preview(type.getLabel() + " " + period, excelDownloadService.fetch(type, from, to));
    }

    public SlipPreview preview(String title, byte[] content) {
        SlipSheet sheet = reader.read(content);
        SlipLayout layout = SlipLayout.of(sheet.headers());
        List<String> cards = sheet.rows().stream().map(layout::format).toList();
        if (cards.isEmpty()) {
            throw new SlipException("인쇄할 내역이 없습니다.");
        }
        return new SlipPreview(title, layout, cards);
    }

    public byte[] export(SlipLayout layout, List<String> cards) {
        if (cards == null || cards.isEmpty()) {
            throw new SlipException("전표를 하나 이상 골라주세요.");
        }
        return writer.write(cards.stream().map(card -> card.replace("\r\n", "\n")).toList(), layout.getRowHeight());
    }
}
