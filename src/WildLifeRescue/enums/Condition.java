package WildLifeRescue.enums;
import WildLifeRescue.exceptions.InvalidPriorityException;

// An enum to store the animal condition
public enum Condition {
    ABANDONED(10), DISPLACED(20), TRAPPED(30), INJURED(40);
    private final int score;

    Condition(int score){
        this.score = score;
    }

    public int getScore(){
        return score;
    }

    // A fromString method to convert a text such as "abandoned" into Condition type
    public static Condition fromString(String value) throws InvalidPriorityException{
        if(value == null || value.isBlank()){
            throw new InvalidPriorityException("Require an animal condition to calculate priority.");
        }
        try{
            String condition = value.trim().toUpperCase();
            return Condition.valueOf(condition);
        }catch(IllegalArgumentException e){
            throw new InvalidPriorityException("Invalid animal condition.Should be injured, trapped, displaced or abandoned.");

        }
    }



}
