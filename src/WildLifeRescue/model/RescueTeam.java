package WildLifeRescue.model;

import WildLifeRescue.enums.AnimalType;
import WildLifeRescue.enums.TeamStatus;
import WildLifeRescue.exceptions.InvalidStatusChangeException;
import WildLifeRescue.exceptions.InvalidTeamException;
import WildLifeRescue.exceptions.TeamUnavailableException;

import java.util.*;

public class RescueTeam{
    private final String teamId;
    private final List<String> teamMembers;
    private final Set<AnimalType> animalCategories;
    private final Set<String> rescueSkills;
    private final Set<String> equipment;
    private final int maxSimultaneousIncidents;
    private TeamStatus currentStatus;
    private int currentWorkload;

    // Constructor for registering a new team
    public RescueTeam(String teamId, List<String> teamMembers, Set<AnimalType> animalCategories, Set<String> rescueSkills,
                      Set<String> equipment, int maxSimultaneousIncidents) throws InvalidTeamException{
        if(teamId == null || teamId.isBlank()){
            throw new InvalidTeamException("Require a team Id to register a team.");
        }
        String trimmedTeamId = teamId.trim();
        List<String> cleanedMembers = cleanMembers(teamMembers);
        if(cleanedMembers.isEmpty()){
            throw new InvalidTeamException("Team "+trimmedTeamId+" must have at least one member.");
        }
        if(animalCategories == null || animalCategories.isEmpty()){
            throw new InvalidTeamException("Team "+trimmedTeamId+" must have at least one animal category.");
        }
        if(maxSimultaneousIncidents<1){
            throw new InvalidTeamException("Maximum simultaneous incidents must be at least 1.");
        }

        this.teamId = trimmedTeamId;
        this.teamMembers = cleanedMembers;
        this.animalCategories = new HashSet<>(animalCategories);
        this.rescueSkills = normalise(rescueSkills);
        this.equipment = normalise(equipment);
        this.maxSimultaneousIncidents = maxSimultaneousIncidents;
        this.currentStatus = TeamStatus.AVAILABLE;
        this.currentWorkload = 0;
    }

    // Constructor to crate objects using the csv file

    public RescueTeam(String teamId, List<String> members, Set<AnimalType> animalCategories,
                      Set<String> skills, Set<String> equipment, int maxSimultaneousIncidents,
                      TeamStatus status, int currentWorkload) throws InvalidTeamException {

        this(teamId, members, animalCategories, skills, equipment, maxSimultaneousIncidents);

        if (status == null) {
            throw new InvalidTeamException("Team status is required for team " + this.teamId + ".");
        }
        if (currentWorkload < 0 || currentWorkload > maxSimultaneousIncidents) {
            throw new InvalidTeamException("Current workload for team " + this.teamId
                    + " must be between 0 and " + maxSimultaneousIncidents + ".");
        }
        if (status == TeamStatus.UNAVAILABLE && currentWorkload > 0) {
            throw new InvalidTeamException("Team " + this.teamId + " cannot be unavailable while it has active incidents.");
        }

        this.currentWorkload = currentWorkload;
        if (status == TeamStatus.UNAVAILABLE) {
            this.currentStatus = TeamStatus.UNAVAILABLE;
        } else if (currentWorkload == maxSimultaneousIncidents) {
            this.currentStatus = TeamStatus.ASSIGNED;
        } else {
            this.currentStatus = status;
        }
    }

    // A helper method to clean the member names
    private static List<String> cleanMembers(List<String> members){
        List<String> cleanedTeam = new ArrayList<>();
        if(members == null){
            return cleanedTeam;
        }
        for(String member:members){
            if(member != null && !(member.isBlank())){
                cleanedTeam.add(member.trim());
            }
        }
        return cleanedTeam;
    }

    //A helper method to normalize skills and equipment
    private static Set<String> normalise(Set<String> items){
        Set<String> cleanedItems = new HashSet<>();
        if(items == null){
            return cleanedItems;
        }
        for(String item:items){
            if(item != null && !(item.isBlank())){
                cleanedItems.add(item.trim().toLowerCase());
            }
        }
        return cleanedItems;
    }

    // Getters
    public String getTeamId() {
        return teamId;
    }

    public List<String> getMembers() {
        return Collections.unmodifiableList(teamMembers);
    }

    public Set<AnimalType> getAnimalCategories() {
        return Collections.unmodifiableSet(animalCategories);
    }

    public Set<String> getSkills() {
        return Collections.unmodifiableSet(rescueSkills);
    }

    public Set<String> getEquipment() {
        return Collections.unmodifiableSet(equipment);
    }

    public int getMaxSimultaneousIncidents() {
        return maxSimultaneousIncidents;
    }

    public synchronized TeamStatus getStatus() {
        return currentStatus;
    }

    public synchronized int getCurrentWorkload() {
        return currentWorkload;
    }

    // Methods to check whether the team has necessary requirements and to return True or Fals
    public boolean canHandle(AnimalType type) {
        return type != null && animalCategories.contains(type);
    }

    public boolean hasEquipment(Set<String> required) {
        return equipment.containsAll(normalise(required));
    }

    public boolean hasSkills(Set<String> required) {
        return rescueSkills.containsAll(normalise(required));
    }

    public Set<String> getMissingEquipment(Set<String> required) {
        Set<String> missing = normalise(required);
        missing.removeAll(equipment);
        return missing;
    }

    public synchronized boolean isAvailable() {
        return currentStatus != TeamStatus.UNAVAILABLE && currentWorkload < maxSimultaneousIncidents;
    }

    // A method to change the workload of the team when a new incident is assigned
    public synchronized void addIncident() throws TeamUnavailableException {
        if (currentStatus == TeamStatus.UNAVAILABLE) {
            throw new TeamUnavailableException("Team " + teamId + " is unavailable.");
        }
        if (currentWorkload >= maxSimultaneousIncidents) {
            throw new TeamUnavailableException("Team " + teamId + " is already handling the maximum of "
                    + maxSimultaneousIncidents + " incidents.");
        }
        currentWorkload++;
        if (currentWorkload == maxSimultaneousIncidents) {
            currentStatus = TeamStatus.ASSIGNED;
        }
    }

    // A method to change the workload of the team when an assigned incident is completed
    public synchronized void completeIncident() {
        if (currentWorkload > 0) {
            currentWorkload--;
        }
        if (currentStatus == TeamStatus.ASSIGNED && currentWorkload < maxSimultaneousIncidents) {
            currentStatus = TeamStatus.AVAILABLE;
        }
    }

    // A method to change the current status by the rescue team
    public synchronized void setStatus(TeamStatus newStatus) throws InvalidStatusChangeException {
        if (newStatus == null) {
            throw new InvalidStatusChangeException("A new team status is required.");
        }
        if (newStatus == TeamStatus.ASSIGNED) {
            throw new InvalidStatusChangeException("ASSIGNED is set automatically when a team reaches its maximum workload.");
        }
        if (newStatus == TeamStatus.UNAVAILABLE) {
            if (currentWorkload > 0) {
                throw new InvalidStatusChangeException("Team " + teamId
                        + " has active incidents. Complete them before marking the team unavailable.");
            }
            currentStatus = TeamStatus.UNAVAILABLE;
        } else {
            currentStatus = (currentWorkload >= maxSimultaneousIncidents) ? TeamStatus.ASSIGNED : TeamStatus.AVAILABLE;
        }
    }

    // to string method
    @Override
    public synchronized String toString() {
        return teamId + " [" + currentStatus + ", " + currentWorkload + "/" + maxSimultaneousIncidents
                + " incidents] Members: " + teamMembers
                + " | Animals: " + animalCategories
                + " | Skills: " + rescueSkills
                + " | Equipment: " + equipment;
    }
}