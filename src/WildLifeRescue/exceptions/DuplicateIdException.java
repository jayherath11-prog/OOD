package WildLifeRescue.exceptions;


public class DuplicateIdException extends RescueException {

    private final String duplicateId;

    public DuplicateIdException(String duplicateId) {
        super("ID already exists: " + duplicateId);
        this.duplicateId = duplicateId;
    }

    public String getDuplicateId() {
        return duplicateId;
    }
}