package WildLifeRescue.service;

import WildLifeRescue.enums.IncidentStatus;
import WildLifeRescue.exceptions.DataFileException;
import WildLifeRescue.exceptions.InvalidStatusChangeException;
import WildLifeRescue.exceptions.InvalidTeamException;
import WildLifeRescue.exceptions.MissingEquipmentException;
import WildLifeRescue.exceptions.RecordNotFoundException;
import WildLifeRescue.exceptions.TeamUnavailableException;
import WildLifeRescue.model.Incident;
import WildLifeRescue.model.RescueTeam;

import java.util.List;

public class AssignmentService {

    private final IncidentManager incidentManager;
    private final TeamManager teamManager;
    private final TeamMatcher teamMatcher;

    public AssignmentService(IncidentManager incidentManager, TeamManager teamManager, TeamMatcher teamMatcher) {
        this.incidentManager = incidentManager;
        this.teamManager = teamManager;
        this.teamMatcher = teamMatcher;
    }

    // Search Available Teams: returns the suitable teams for a pending incident, most suitable first
    public List<RescueTeam> searchAvailableTeams(String incidentId)
            throws RecordNotFoundException, InvalidStatusChangeException {
        Incident incident = incidentManager.findIncident(incidentId);
        checkPending(incident);
        return teamMatcher.findSuitableTeams(incident, teamManager.getAllTeams());
    }

    // Place Incident in Pending Assignment: used when no suitable team is found
    public String placeInPendingAssignment(String incidentId)
            throws RecordNotFoundException, InvalidStatusChangeException {
        Incident incident = incidentManager.findIncident(incidentId);
        checkPending(incident);
        // A new incident is already PENDING_ASSIGNMENT, so it simply stays in the pending list
        return "No suitable team is available. Incident " + incident.getIncidentId()
                + " remains in Pending Assignment (priority " + incident.getPriorityLevel() + ").";
    }

    // Assign Rescue Team: checks the chosen team, assigns it, then saves both files
    public synchronized void assignTeam(String incidentId, String teamId)
            throws RecordNotFoundException, InvalidStatusChangeException, InvalidTeamException,
            MissingEquipmentException, TeamUnavailableException, DataFileException {

        Incident incident = incidentManager.findIncident(incidentId);
        RescueTeam team = teamManager.findTeam(teamId);
        checkPending(incident);

        if (!team.canHandle(incident.getAnimalType())) {
            throw new InvalidTeamException("Team " + team.getTeamId() + " cannot handle "
                    + incident.getAnimalType() + " incidents.");
        }
        if (!team.hasSkills(incident.getRequiredSkills())) {
            throw new InvalidTeamException("Team " + team.getTeamId()
                    + " does not have the required skills: " + incident.getRequiredSkills());
        }

        // Incident.assignTeam() checks the equipment and calls team.addIncident(), which checks availability
        incident.assignTeam(team);

        incidentManager.saveIncidents();
        teamManager.saveTeams();
    }

    private void checkPending(Incident incident) throws InvalidStatusChangeException {
        if (incident.getStatus() != IncidentStatus.PENDING_ASSIGNMENT) {
            throw new InvalidStatusChangeException("Incident " + incident.getIncidentId() + " is "
                    + incident.getStatus() + ", not Pending Assignment.");
        }
    }
}
