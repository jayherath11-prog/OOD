package WildLifeRescue.enums;
import WildLifeRescue.exceptions.InvalidAnimalTypeException;

public enum AnimalType {
    BIRD, REPTILE, MAMMAL;

    // A fromString method to convert text such as "reptile" to AnimalType
    public static AnimalType fromString(String value) throws InvalidAnimalTypeException{
        if (value == null || value.isBlank()){
            throw new InvalidAnimalTypeException("Animal type is required.");
        }
        try{
            String animalType = value.trim().toUpperCase();
            return AnimalType.valueOf(animalType);
        } catch (IllegalArgumentException e) {
            throw new InvalidAnimalTypeException("Incorrect animal type "+value.trim()+". Must be bird, reptile or mammal.");

        }
    }
}
