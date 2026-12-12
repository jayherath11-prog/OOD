package WildLifeRescue.service;

import WildLifeRescue.enums.PriorityLevel;
import WildLifeRescue.exceptions.InvalidPriorityException;
import WildLifeRescue.model.Incident;

public class PriorityCalculator {

    private static final int IMMEDIATE_DANGER_POINTS = 30;
    private static final int ONE_ANIMAL_POINTS = 5;
    private static final int TWO_TO_THREE_ANIMALS_POINTS = 10;
    private static final int FOUR_OR_MORE_ANIMALS_POINTS = 15;

    // Adds up the points from the four priority factors
    public int calculateScore(Incident incident) throws InvalidPriorityException {
        if (incident == null) {
            throw new InvalidPriorityException("An incident is required to calculate priority.");
        }
        if (incident.getCondition() == null || incident.getLocationRisk() == null) {
            throw new InvalidPriorityException("Incident " + incident.getIncidentId()
                    + " is missing information needed to calculate priority.");
        }

        int score = incident.getCondition().getScore();
        if (incident.isImmediateDanger()) {
            score += IMMEDIATE_DANGER_POINTS;
        }
        score += animalPoints(incident.getNumberOfAnimals());
        score += incident.getLocationRisk().getScore();
        return score;
    }

    // Returns the priority level for a score
    public PriorityLevel classify(int score) throws InvalidPriorityException {
        return PriorityLevel.fromScore(score);
    }

    // Calculates the score and stores the score and level in the incident
    public PriorityLevel assess(Incident incident) throws InvalidPriorityException {
        int score = calculateScore(incident);
        incident.setPriority(score);
        return incident.getPriorityLevel();
    }

    // 1 animal = 5, 2-3 animals = 10, 4 or more = 15
    private int animalPoints(int numberOfAnimals) throws InvalidPriorityException {
        if (numberOfAnimals < 1) {
            throw new InvalidPriorityException("Number of animals must be at least 1.");
        }
        if (numberOfAnimals == 1) {
            return ONE_ANIMAL_POINTS;
        }
        if (numberOfAnimals <= 3) {
            return TWO_TO_THREE_ANIMALS_POINTS;
        }
        return FOUR_OR_MORE_ANIMALS_POINTS;
    }
}