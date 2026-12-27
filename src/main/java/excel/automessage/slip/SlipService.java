package excel.automessage.slip;

import excel.automessage.scraping.KhanExportType;
import excel.automessage.service.file.ExcelFileStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SlipService {

    private final SlipSheetReader reader;
    private final SlipWorkbookWriter writer;
    private final ExcelFileStore fileStore;

    public byte[] convertReceived(KhanExportType type) {
        return convert(fileStore.read(type.getFileName())
                .orElseThrow(() -> new SlipException("받아 둔 " + type.getLabel() + " 파일이 없습니다.")));
    }

    public byte[] convert(byte[] content) {
        SlipSheet sheet = reader.read(content);
        SlipLayout layout = SlipLayout.of(sheet.headers());
        List<String> cards = sheet.rows().stream().map(layout::format).toList();
        if (cards.isEmpty()) {
            throw new SlipException("인쇄할 내역이 없습니다.");
        }
        log.info("인쇄용 전표 변환: {} {}건", layout, cards.size());
        return writer.write(cards, layout.getRowHeight());
    }
}
