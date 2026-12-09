package WildLifeRescue.enums;
import WildLifeRescue.exceptions.InvalidPriorityException;


// enum to store the priority level categories
public enum PriorityLevel {
    CRITICAL(70), HIGH(50), MEDIUM(30), LOW(0);
    // An attribute to store the minimum priority score of each category.
    private final int minScore;

    PriorityLevel(int score){
        this.minScore = score;
    }

    public int getMinScore(){
        return minScore;
    }

    // A method to convert the priority score into a priority category
    public static PriorityLevel fromScore(int score) throws InvalidPriorityException{
        if(score>100 || score<0){
            throw new InvalidPriorityException("Priority score '"+score+"' is out of range.(0-100)");
        }
        for(PriorityLevel priorityLevel: values()){
            if(score>=priorityLevel.minScore){
                return priorityLevel;
            }
        }
        return LOW;
    }
}
