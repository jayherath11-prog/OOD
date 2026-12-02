package WildLifeRescue.exceptions;


public class InvalidCsvDataException extends RescueException {

    private final int lineNumber;

    public InvalidCsvDataException(int lineNumber, String message) {
        super("Line " + lineNumber + ": " + message);
        this.lineNumber = lineNumber;
    }

    public int getLineNumber() {
        return lineNumber;
    }
}