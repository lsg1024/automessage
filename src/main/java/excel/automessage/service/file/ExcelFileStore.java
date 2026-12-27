package excel.automessage.service.file;

import excel.automessage.scraping.ScrapingException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.Optional;

@Component
public class ExcelFileStore {

    private final Path directory;

    public ExcelFileStore(@Value("${FILE_PATH}") String directory) {
        this.directory = Path.of(directory);
    }

    public void replace(String fileName, byte[] content) {
        Path target = directory.resolve(fileName);
        Path partial = directory.resolve(fileName + ".part");
        try {
            Files.write(partial, content);
            Files.move(partial, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new ScrapingException(fileName + " 저장에 실패했습니다.", e);
        }
    }

    public Optional<byte[]> read(String fileName) {
        Path file = directory.resolve(fileName);
        try {
            return Files.exists(file) ? Optional.of(Files.readAllBytes(file)) : Optional.empty();
        } catch (IOException e) {
            throw new ScrapingException(fileName + " 파일을 읽지 못했습니다.", e);
        }
    }

    public Optional<Instant> lastModified(String fileName) {
        Path file = directory.resolve(fileName);
        try {
            return Files.exists(file)
                    ? Optional.of(Files.getLastModifiedTime(file).toInstant())
                    : Optional.empty();
        } catch (IOException e) {
            return Optional.empty();
        }
    }
}
