package WildLifeRescue.model;

import WildLifeRescue.enums.AnimalType;
import WildLifeRescue.enums.TeamStatus;
import WildLifeRescue.exceptions.InvalidStatusChangeException;
import WildLifeRescue.exceptions.InvalidTeamException;
import WildLifeRescue.exceptions.TeamUnavailableException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class RescueTeam {
    private final String teamId;
    private final List<String> members;
    private final Set<AnimalType> animalCategories;
    private final Set<String> skills;
    private final Set<String> equipment;
    private final int maxSimultaneousIncidents;
    private TeamStatus status;
    private int currentWorkload;

    public RescueTeam(String teamId, List<String> members, Set<AnimalType> animalCategories,
                      Set<String> skills, Set<String> equipment, int maxSimultaneousIncidents)
            throws InvalidTeamException {

        if (teamId == null || teamId.isBlank()) {
            throw new InvalidTeamException("Team ID is required.");
        }
        List<String> cleanedMembers = cleanMembers(members);
        if (cleanedMembers.isEmpty()) {
            throw new InvalidTeamException("Team " + teamId.trim() + " must have at least one member.");
        }
        if (animalCategories == null || animalCategories.isEmpty()) {
            throw new InvalidTeamException("Team " + teamId.trim() + " must handle at least one animal category.");
        }
        if (maxSimultaneousIncidents < 1) {
            throw new InvalidTeamException("Maximum simultaneous incidents must be at least 1.");
        }

        this.teamId = teamId.trim();
        this.members = cleanedMembers;
        this.animalCategories = new HashSet<>(animalCategories);
        this.skills = normalise(skills);
        this.equipment = normalise(equipment);
        this.maxSimultaneousIncidents = maxSimultaneousIncidents;
        this.status = TeamStatus.AVAILABLE;
        this.currentWorkload = 0;
    }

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
            this.status = TeamStatus.UNAVAILABLE;
        } else if (currentWorkload == maxSimultaneousIncidents) {
            this.status = TeamStatus.ASSIGNED;
        } else {
            this.status = status;
        }
    }

    private static List<String> cleanMembers(List<String> members) {
        List<String> cleaned = new ArrayList<>();
        if (members != null) {
            for (String member : members) {
                if (member != null && !member.isBlank()) {
                    cleaned.add(member.trim());
                }
            }
        }
        return cleaned;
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

    public String getTeamId() {
        return teamId;
    }

    public List<String> getMembers() {
        return Collections.unmodifiableList(members);
    }

    public Set<AnimalType> getAnimalCategories() {
        return Collections.unmodifiableSet(animalCategories);
    }

    public Set<String> getSkills() {
        return Collections.unmodifiableSet(skills);
    }

    public Set<String> getEquipment() {
        return Collections.unmodifiableSet(equipment);
    }

    public int getMaxSimultaneousIncidents() {
        return maxSimultaneousIncidents;
    }

    public synchronized TeamStatus getStatus() {
        return status;
    }

    public synchronized int getCurrentWorkload() {
        return currentWorkload;
    }

    public boolean canHandle(AnimalType type) {
        return type != null && animalCategories.contains(type);
    }

    public boolean hasEquipment(Set<String> required) {
        return equipment.containsAll(normalise(required));
    }

    public boolean hasSkills(Set<String> required) {
        return skills.containsAll(normalise(required));
    }

    public Set<String> getMissingEquipment(Set<String> required) {
        Set<String> missing = normalise(required);
        missing.removeAll(equipment);
        return missing;
    }

    public synchronized boolean isAvailable() {
        return status != TeamStatus.UNAVAILABLE && currentWorkload < maxSimultaneousIncidents;
    }

    public synchronized void addIncident() throws TeamUnavailableException {
        if (status == TeamStatus.UNAVAILABLE) {
            throw new TeamUnavailableException("Team " + teamId + " is unavailable.");
        }
        if (currentWorkload >= maxSimultaneousIncidents) {
            throw new TeamUnavailableException("Team " + teamId + " is already handling the maximum of "
                    + maxSimultaneousIncidents + " incidents.");
        }
        currentWorkload++;
        if (currentWorkload == maxSimultaneousIncidents) {
            status = TeamStatus.ASSIGNED;
        }
    }

    public synchronized void completeIncident() {
        if (currentWorkload > 0) {
            currentWorkload--;
        }
        if (status == TeamStatus.ASSIGNED && currentWorkload < maxSimultaneousIncidents) {
            status = TeamStatus.AVAILABLE;
        }
    }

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
            status = TeamStatus.UNAVAILABLE;
        } else {
            status = (currentWorkload >= maxSimultaneousIncidents) ? TeamStatus.ASSIGNED : TeamStatus.AVAILABLE;
        }
    }

    @Override
    public synchronized String toString() {
        return teamId + " [" + status + ", " + currentWorkload + "/" + maxSimultaneousIncidents
                + " incidents] Members: " + members
                + " | Animals: " + animalCategories
                + " | Skills: " + skills
                + " | Equipment: " + equipment;
    }
}