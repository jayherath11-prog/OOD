package WildLifeRescue.service;

import WildLifeRescue.model.Incident;
import WildLifeRescue.model.RescueTeam;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class TeamMatcher {

    // Returns the teams that can take this incident, most suitable first (empty list if none)
    public List<RescueTeam> findSuitableTeams(Incident incident, List<RescueTeam> teams) {
        List<RescueTeam> suitable = new ArrayList<>();
        if (incident == null || teams == null) {
            return suitable;
        }

        for (RescueTeam team : teams) {
            if (isSuitable(team, incident)) {
                suitable.add(team);
            }
        }

        // Lowest workload first; then the team with more spare capacity; then by ID
        suitable.sort(Comparator.comparingInt(RescueTeam::getCurrentWorkload)
                .thenComparing(Comparator.comparingInt(this::spareCapacity).reversed())
                .thenComparing(RescueTeam::getTeamId));
        return suitable;
    }

    // A team is suitable only if it passes every check
    public boolean isSuitable(RescueTeam team, Incident incident) {
        return team != null
                && team.canHandle(incident.getAnimalType())
                && team.hasSkills(incident.getRequiredSkills())
                && team.hasEquipment(incident.getSpecialRequirements())
                && team.isAvailable();
    }

    private int spareCapacity(RescueTeam team) {
        return team.getMaxSimultaneousIncidents() - team.getCurrentWorkload();
    }
}