package WildLifeRescue.model;

import WildLifeRescue.enums.AnimalType;
import WildLifeRescue.enums.Condition;
import WildLifeRescue.enums.IncidentStatus;
import WildLifeRescue.enums.LocationRisk;
import WildLifeRescue.enums.PriorityLevel;
import WildLifeRescue.exceptions.InvalidAnimalTypeException;
import WildLifeRescue.exceptions.InvalidPriorityException;
import WildLifeRescue.exceptions.InvalidReporterException;
import WildLifeRescue.exceptions.InvalidStatusChangeException;
import WildLifeRescue.exceptions.MissingEquipmentException;
import WildLifeRescue.exceptions.MissingLocationException;
import WildLifeRescue.exceptions.TeamUnavailableException;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class Incident {
    private final String incidentId;
    private final AnimalType animalType;
    private final Condition condition;
    private final String location;
    private final LocationRisk locationRisk;
    private final int numberOfAnimals;
    private final boolean immediateDanger;
    private final Set<String> specialRequirements;
    private final Set<String> requiredSkills;
    private final Reporter reporter;
    private int priorityScore;
    private PriorityLevel priorityLevel;
    private IncidentStatus status;
    private RescueTeam assignedTeam;

    public Incident(String incidentId, AnimalType animalType, Condition condition, String location,
                    LocationRisk locationRisk, int numberOfAnimals, boolean immediateDanger,
                    Set<String> specialRequirements, Set<String> requiredSkills, Reporter reporter)
            throws InvalidAnimalTypeException, InvalidPriorityException,
            MissingLocationException, InvalidReporterException {

        if (incidentId == null || incidentId.isBlank()) {
            throw new IllegalArgumentException("Incident ID is required.");
        }
        if (animalType == null) {
            throw new InvalidAnimalTypeException("Animal type is required.");
        }
        if (condition == null) {
            throw new InvalidPriorityException("Animal condition is required to calculate priority.");
        }
        if (location == null || location.isBlank()) {
            throw new MissingLocationException("Location is required.");
        }
        if (locationRisk == null) {
            throw new InvalidPriorityException("Location risk is required to calculate priority.");
        }
        if (numberOfAnimals < 1) {
            throw new InvalidPriorityException("Number of animals must be at least 1.");
        }
        if (reporter == null) {
            throw new InvalidReporterException("Reporter contact details are required.");
        }

        this.incidentId = incidentId.trim();
        this.animalType = animalType;
        this.condition = condition;
        this.location = location.trim();
        this.locationRisk = locationRisk;
        this.numberOfAnimals = numberOfAnimals;
        this.immediateDanger = immediateDanger;
        this.specialRequirements = normalise(specialRequirements);
        this.requiredSkills = normalise(requiredSkills);
        this.reporter = reporter;
        this.priorityScore = -1;
        this.priorityLevel = null;
        this.status = IncidentStatus.PENDING_ASSIGNMENT;
        this.assignedTeam = null;
    }

    public Incident(String incidentId, AnimalType animalType, Condition condition, String location,
                    LocationRisk locationRisk, int numberOfAnimals, boolean immediateDanger,
                    Set<String> specialRequirements, Set<String> requiredSkills, Reporter reporter,
                    int priorityScore, IncidentStatus status)
            throws InvalidAnimalTypeException, InvalidPriorityException,
            MissingLocationException, InvalidReporterException {

        this(incidentId, animalType, condition, location, locationRisk, numberOfAnimals,
                immediateDanger, specialRequirements, requiredSkills, reporter);

        if (status == null) {
            throw new IllegalArgumentException("Incident status is required for incident " + this.incidentId + ".");
        }
        setPriority(priorityScore);
        this.status = status;
    }

    private static Set<String> normalise(Set<String> items) {
        Set<String> cleaned = new HashSet<>();
        if (items != null) {
            for (String item : items) {
                if (item != null && !item.isBlank()) {
                    cleaned.add(item.trim().toLowerCase());
                }
            }
        }
        return cleaned;
    }

    public String getIncidentId() {
        return incidentId;
    }

    public AnimalType getAnimalType() {
        return animalType;
    }

    public Condition getCondition() {
        return condition;
    }

    public String getLocation() {
        return location;
    }

    public LocationRisk getLocationRisk() {
        return locationRisk;
    }

    public int getNumberOfAnimals() {
        return numberOfAnimals;
    }

    public boolean isImmediateDanger() {
        return immediateDanger;
    }

    public Set<String> getSpecialRequirements() {
        return Collections.unmodifiableSet(specialRequirements);
    }

    public Set<String> getRequiredSkills() {
        return Collections.unmodifiableSet(requiredSkills);
    }

    public Reporter getReporter() {
        return reporter;
    }

    public synchronized int getPriorityScore() {
        return priorityScore;
    }

    public synchronized PriorityLevel getPriorityLevel() {
        return priorityLevel;
    }

    public synchronized boolean hasPriority() {
        return priorityLevel != null;
    }

    public synchronized IncidentStatus getStatus() {
        return status;
    }

    public synchronized RescueTeam getAssignedTeam() {
        return assignedTeam;
    }

    public synchronized void setPriority(int score) throws InvalidPriorityException {
        this.priorityLevel = PriorityLevel.fromScore(score);
        this.priorityScore = score;
    }

    public synchronized void assignTeam(RescueTeam team)
            throws InvalidStatusChangeException, MissingEquipmentException, TeamUnavailableException {

        if (team == null) {
            throw new IllegalArgumentException("A team is required.");
        }
        if (status != IncidentStatus.PENDING_ASSIGNMENT) {
            throw new InvalidStatusChangeException("Incident " + incidentId + " is " + status
                    + " and cannot be assigned a team.");
        }
        if (!team.hasEquipment(specialRequirements)) {
            throw new MissingEquipmentException(team.getTeamId(), team.getMissingEquipment(specialRequirements));
        }
        team.addIncident();
        this.assignedTeam = team;
        this.status = IncidentStatus.ASSIGNED;
    }

    public synchronized void restoreAssignedTeam(RescueTeam team) {
        if (status != IncidentStatus.PENDING_ASSIGNMENT) {
            this.assignedTeam = team;
        }
    }

    public synchronized void updateStatus(IncidentStatus newStatus) throws InvalidStatusChangeException {
        if (newStatus == null) {
            throw new InvalidStatusChangeException("A new incident status is required.");
        }
        if (newStatus == IncidentStatus.ASSIGNED) {
            throw new InvalidStatusChangeException("Use Assign Rescue Team to assign incident " + incidentId + ".");
        }
        if (!status.canChangeTo(newStatus)) {
            throw new InvalidStatusChangeException("Incident " + incidentId + " cannot change from "
                    + status + " to " + newStatus + ".");
        }
        this.status = newStatus;
        if (newStatus == IncidentStatus.COMPLETED && assignedTeam != null) {
            assignedTeam.completeIncident();
        }
    }

    public synchronized String getDetails() {
        return "Incident ID:          " + incidentId
                + "\nAnimal type:          " + animalType
                + "\nCondition:            " + condition
                + "\nLocation:             " + location + " (risk: " + locationRisk + ")"
                + "\nNumber of animals:    " + numberOfAnimals
                + "\nImmediate danger:     " + (immediateDanger ? "Yes" : "No")
                + "\nSpecial requirements: " + (specialRequirements.isEmpty() ? "None" : specialRequirements)
                + "\nRequired skills:      " + (requiredSkills.isEmpty() ? "None" : requiredSkills)
                + "\nReporter:             " + reporter
                + "\nPriority:             " + (priorityLevel == null ? "Not assessed" : priorityLevel + " (" + priorityScore + ")")
                + "\nStatus:               " + status
                + "\nAssigned team:        " + (assignedTeam == null ? "None" : assignedTeam.getTeamId());
    }

    @Override
    public synchronized String toString() {
        return incidentId + " | " + animalType + " | " + condition + " | " + location
                + " | " + (priorityLevel == null ? "Not assessed" : priorityLevel + " (" + priorityScore + ")")
                + " | " + status
                + (assignedTeam == null ? "" : " | Team " + assignedTeam.getTeamId());
    }
}