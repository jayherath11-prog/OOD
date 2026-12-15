package WildLifeRescue.service;

import WildLifeRescue.enums.TeamStatus;
import WildLifeRescue.exceptions.DataFileException;
import WildLifeRescue.exceptions.DuplicateIdException;
import WildLifeRescue.exceptions.InvalidStatusChangeException;
import WildLifeRescue.exceptions.RecordNotFoundException;
import WildLifeRescue.model.RescueTeam;
import WildLifeRescue.repository.TeamCsvRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TeamManager {

    private final Map<String, RescueTeam> teams = new LinkedHashMap<>();
    private final TeamCsvRepository repository;
    private final List<String> loadWarnings = new ArrayList<>();

    public TeamManager(TeamCsvRepository repository) {
        this.repository = repository;
    }

    // Loads all teams from the CSV file (must run before loading incidents)
    public synchronized void loadTeams() throws DataFileException {
        teams.clear();
        loadWarnings.clear();

        for (RescueTeam team : repository.loadFile()) {
            teams.put(key(team.getTeamId()), team);
        }
        loadWarnings.addAll(repository.getWarnings());
    }

    // Messages about rows skipped during the last load
    public synchronized List<String> getLoadWarnings() {
        return Collections.unmodifiableList(new ArrayList<>(loadWarnings));
    }

    // Register Rescue Team: stores a new team and saves the file
    public synchronized void registerTeam(RescueTeam team) throws DuplicateIdException, DataFileException {
        if (team == null) {
            throw new IllegalArgumentException("A team is required.");
        }
        String key = key(team.getTeamId());
        if (teams.containsKey(key)) {
            throw new DuplicateIdException(team.getTeamId());
        }

        teams.put(key, team);
        try {
            saveTeams();
        } catch (DataFileException e) {
            teams.remove(key);   // undo, so memory matches the file
            throw e;
        }
    }

    // Finds a team by its ID (not case-sensitive)
    public synchronized RescueTeam findTeam(String teamId) throws RecordNotFoundException {
        RescueTeam team = (teamId == null) ? null : teams.get(key(teamId));
        if (team == null) {
            throw new RecordNotFoundException("No rescue team found with ID '" + teamId + "'.");
        }
        return team;
    }

    public synchronized boolean teamExists(String teamId) {
        return teamId != null && teams.containsKey(key(teamId));
    }

    public synchronized List<RescueTeam> getAllTeams() {
        return new ArrayList<>(teams.values());
    }

    // Update Team Status: the team checks its own rules, then the file is saved
    public synchronized RescueTeam updateTeamStatus(String teamId, TeamStatus newStatus)
            throws RecordNotFoundException, InvalidStatusChangeException, DataFileException {
        RescueTeam team = findTeam(teamId);
        team.setStatus(newStatus);
        saveTeams();
        return team;
    }

    public synchronized void saveTeams() throws DataFileException {
        repository.saveAll(new ArrayList<>(teams.values()));
    }

    // Map keys are trimmed and upper-case, so "t01" and "T01" find the same team
    private static String key(String teamId) {
        return teamId.trim().toUpperCase();
    }
}