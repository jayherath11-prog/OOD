package WildLifeRescue.service;

import WildLifeRescue.enums.IncidentStatus;
import WildLifeRescue.exceptions.DataFileException;
import WildLifeRescue.exceptions.DuplicateIdException;
import WildLifeRescue.exceptions.InvalidPriorityException;
import WildLifeRescue.exceptions.InvalidStatusChangeException;
import WildLifeRescue.exceptions.RecordNotFoundException;
import WildLifeRescue.model.Incident;
import WildLifeRescue.model.RescueTeam;
import WildLifeRescue.repository.IncidentCsvRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class IncidentManager {

    private static final String ID_PREFIX = "INC-";

    private final Map<String, Incident> incidents = new LinkedHashMap<>();
    private final IncidentCsvRepository repository;
    private final PriorityCalculator priorityCalculator;
    private final AtomicInteger idCounter = new AtomicInteger(0);
    private final List<String> loadWarnings = new ArrayList<>();

    public IncidentManager(IncidentCsvRepository repository, PriorityCalculator priorityCalculator) {
        this.repository = repository;
        this.priorityCalculator = priorityCalculator;
    }

    // Loads incidents from the CSV file and reconnects each one to its assigned team
    public synchronized void loadIncidents(List<RescueTeam> teams) throws DataFileException {
        incidents.clear();
        loadWarnings.clear();

        List<Incident> loaded = repository.loadFile();
        loadWarnings.addAll(repository.getWarnings());

        Map<String, RescueTeam> teamsById = new HashMap<>();
        for (RescueTeam team : teams) {
            teamsById.put(team.getTeamId(), team);
        }

        int highestNumber = 0;
        for (Incident incident : loaded) {
            String teamId = repository.getAssignedTeamId(incident.getIncidentId());
            if (teamId != null) {
                RescueTeam team = teamsById.get(teamId);
                if (team == null) {
                    loadWarnings.add("Incident " + incident.getIncidentId() + " refers to unknown team " + teamId + ".");
                } else {
                    incident.restoreAssignedTeam(team);
                }
            }
            incidents.put(incident.getIncidentId(), incident);
            highestNumber = Math.max(highestNumber, idNumber(incident.getIncidentId()));
        }
        idCounter.set(highestNumber);
    }

    // Messages about rows skipped or problems found during the last load
    public synchronized List<String> getLoadWarnings() {
        return Collections.unmodifiableList(new ArrayList<>(loadWarnings));
    }

    // Returns the next unique incident ID, e.g. INC-017 (thread-safe)
    public String generateNextId() {
        return String.format(ID_PREFIX + "%03d", idCounter.incrementAndGet());
    }

    // Report Incident: calculates the priority, stores the incident and saves the file
    public synchronized void reportIncident(Incident incident)
            throws DuplicateIdException, InvalidPriorityException, DataFileException {
        if (incident == null) {
            throw new IllegalArgumentException("An incident is required.");
        }
        if (incidents.containsKey(incident.getIncidentId())) {
            throw new DuplicateIdException(incident.getIncidentId());
        }

        priorityCalculator.assess(incident);
        incidents.put(incident.getIncidentId(), incident);

        try {
            saveIncidents();
        } catch (DataFileException e) {
            incidents.remove(incident.getIncidentId());   // undo, so memory matches the file
            throw e;
        }
    }

    // Finds an incident by its ID
    public synchronized Incident findIncident(String incidentId) throws RecordNotFoundException {
        Incident incident = (incidentId == null) ? null : incidents.get(incidentId.trim().toUpperCase());
        if (incident == null) {
            throw new RecordNotFoundException("No incident found with ID '" + incidentId + "'.");
        }
        return incident;
    }

    public synchronized List<Incident> getAllIncidents() {
        return new ArrayList<>(incidents.values());
    }

    // Pending incidents, highest priority first (View Incident for the coordinator)
    public synchronized List<Incident> getPendingIncidents() {
        List<Incident> pending = getIncidentsWithStatus(IncidentStatus.PENDING_ASSIGNMENT);
        pending.sort(Comparator.comparingInt(Incident::getPriorityScore).reversed()
                .thenComparing(Incident::getIncidentId));
        return pending;
    }

    public synchronized List<Incident> getCompletedIncidents() {
        return getIncidentsWithStatus(IncidentStatus.COMPLETED);
    }

    // Active incidents assigned to one team (View Incident for a rescue team)
    public synchronized List<Incident> getIncidentsForTeam(String teamId) {
        List<Incident> result = new ArrayList<>();
        for (Incident incident : incidents.values()) {
            RescueTeam team = incident.getAssignedTeam();
            boolean active = incident.getStatus() == IncidentStatus.ASSIGNED
                    || incident.getStatus() == IncidentStatus.IN_PROGRESS;
            if (team != null && active && team.getTeamId().equalsIgnoreCase(teamId.trim())) {
                result.add(incident);
            }
        }
        return result;
    }

    // Update Incident Status: changes the status and saves the file
    // (if the incident is completed, the caller must also save the teams, because the team's workload changed)
    public synchronized Incident updateStatus(String incidentId, IncidentStatus newStatus)
            throws RecordNotFoundException, InvalidStatusChangeException, DataFileException {
        Incident incident = findIncident(incidentId);
        incident.updateStatus(newStatus);
        saveIncidents();
        return incident;
    }

    public synchronized void saveIncidents() throws DataFileException {
        repository.saveAll(new ArrayList<>(incidents.values()));
    }

    private List<Incident> getIncidentsWithStatus(IncidentStatus status) {
        List<Incident> result = new ArrayList<>();
        for (Incident incident : incidents.values()) {
            if (incident.getStatus() == status) {
                result.add(incident);
            }
        }
        return result;
    }

    // Gets the number from an ID like "INC-017"; returns 0 if the ID is in another format
    private static int idNumber(String incidentId) {
        if (!incidentId.startsWith(ID_PREFIX)) {
            return 0;
        }
        try {
            return Integer.parseInt(incidentId.substring(ID_PREFIX.length()));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}