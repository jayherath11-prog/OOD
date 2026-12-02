package WildLifeRescue.exceptions;
import java.util.Set;


public class MissingEquipmentException extends RescueException {

    private final Set<String> missingEquipment;

    public MissingEquipmentException(String teamId, Set<String> missingEquipment) {
        super("Team " + teamId + " is missing required equipment: " + missingEquipment);
        this.missingEquipment = missingEquipment;
    }

    public Set<String> getMissingEquipment() {
        return missingEquipment;
    }
}
