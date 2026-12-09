package WildLifeRescue.enums;


// enum to store the team statuses
public enum TeamStatus {
    AVAILABLE, ASSIGNED, UNAVAILABLE;

    // A method to convert a String such as "available" to TeamStatus type
    public static TeamStatus fromString(String value){
        if(value == null || value.isBlank()){
            throw new IllegalArgumentException("Team status is required.");
        }
        try{
            String teamStatus = value.trim().toUpperCase();
            return TeamStatus.valueOf(teamStatus);
        } catch (IllegalArgumentException e){
            throw new IllegalArgumentException("Invalid team status '" + value.trim() + "'. Must be available, assigned or unavailable.");
        }
    }
}
