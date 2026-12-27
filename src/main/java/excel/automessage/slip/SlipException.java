package excel.automessage.slip;

public class SlipException extends RuntimeException {

    public SlipException(String message) {
        super(message);
    }

    public SlipException(String message, Throwable cause) {
        super(message, cause);
    }
}
