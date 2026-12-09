package WildLifeRescue.enums;

// enum to store the incident statuses of each incident.
public enum IncidentStatus {
    PENDING_ASSIGNMENT, ASSIGNED, IN_PROGRESS, COMPLETED;

    // a method to convert a String into an IncidentStatus enum.
    public static IncidentStatus fromString(String value){
        if(value == null || value.isBlank()){
            throw new IllegalArgumentException("An incident status is required.");
        }
        try{
            String incidentStatus = value.trim().toUpperCase().replace(" ","_");
            return IncidentStatus.valueOf(incidentStatus);
        } catch (IllegalArgumentException e){
            throw new IllegalArgumentException(
                    "Invalid incident status '" + value.trim() + "'. Must be pending assignment, assigned, in progress or completed.");
        }
    }

    // A method to restrict the user from updating invalid statuses.
    public boolean canChangeTo(IncidentStatus next){
        return switch(this){
            case PENDING_ASSIGNMENT -> next == ASSIGNED;
            case ASSIGNED -> next == IN_PROGRESS;
            case IN_PROGRESS -> next == COMPLETED;
            case COMPLETED -> false;

        };

    }
}