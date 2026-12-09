package WildLifeRescue.enums;
import WildLifeRescue.exceptions.InvalidPriorityException;

// An enum to store the location risk of animals
public enum LocationRisk {
    LOW(0), MODERATE(10), HIGH(15);
    private final int score;

    LocationRisk(int score){
        this.score = score;
    }

    public int getScore(){
        return score;
    }

    // A fromString method to convert a String such as "low" into LocationRisk type
    public static LocationRisk fromString(String value) throws InvalidPriorityException{
        if(value == null || value.isBlank()){
            throw new InvalidPriorityException("Location risk is required to calculate the priority score.");
        }
        try{
            String locationRisk = value.trim().toUpperCase();
            return LocationRisk.valueOf(locationRisk);
        } catch (IllegalArgumentException e){
            throw new InvalidPriorityException("Invalid location risk ' "+ value.trim()+" '. Should be low, moderate or high.");

        }
    }

}
