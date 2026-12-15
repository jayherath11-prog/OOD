package WildLifeRescue.concurrency;

import WildLifeRescue.enums.PriorityLevel;
import WildLifeRescue.exceptions.DataFileException;
import WildLifeRescue.model.Incident;
import WildLifeRescue.model.RescueTeam;
import WildLifeRescue.service.IncidentManager;
import WildLifeRescue.service.PriorityCalculator;
import WildLifeRescue.service.TeamManager;
import WildLifeRescue.service.TeamMatcher;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

// Owns the thread pool and runs the three concurrent features from the brief
public class ConcurrentProcessor {

    private final ExecutorService pool;
    private final IncidentManager incidentManager;
    private final TeamManager teamManager;
    private final PriorityCalculator priorityCalculator;
    private final TeamMatcher teamMatcher;

    public ConcurrentProcessor(IncidentManager incidentManager, TeamManager teamManager,
                               PriorityCalculator priorityCalculator, TeamMatcher teamMatcher) {
        this.incidentManager = incidentManager;
        this.teamManager = teamManager;
        this.priorityCalculator = priorityCalculator;
        this.teamMatcher = teamMatcher;
        // CPU-bound work, so one worker thread per available processor
        this.pool = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());
    }

    // (a) Processes every report in a batch file at the same time; returns one message per report
    public List<String> processIncomingReports(String batchFilePath) throws DataFileException {
        List<String> results = Collections.synchronizedList(new ArrayList<>());
        List<Future<?>> futures = new ArrayList<>();
        Path file = Path.of(batchFilePath);

        try (BufferedReader reader = Files.newBufferedReader(file)) {
            reader.readLine();   // skip the header row
            int lineNumber = 1;
            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (!line.isBlank()) {
                    futures.add(pool.submit(new ReportProcessingTask(line, lineNumber, incidentManager, results)));
                }
            }
        } catch (IOException e) {
            throw new DataFileException("Could not read batch file: " + file, e);
        }

        for (Future<?> future : futures) {
            try {
                future.get();
            } catch (ExecutionException e) {
                results.add("A report could not be processed: " + e.getCause().getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                results.add("Processing was interrupted.");
                break;
            }
        }
        return results;
    }

    // (b) Recalculates the priority of the given incidents at the same time, then saves them
    public List<String> calculatePriorities(List<Incident> incidents) throws DataFileException {
        Map<Incident, Future<PriorityLevel>> futures = new LinkedHashMap<>();
        for (Incident incident : incidents) {
            futures.put(incident, pool.submit(new PriorityTask(incident, priorityCalculator)));
        }

        List<String> results = new ArrayList<>();
        for (Map.Entry<Incident, Future<PriorityLevel>> entry : futures.entrySet()) {
            String id = entry.getKey().getIncidentId();
            try {
                PriorityLevel level = entry.getValue().get();
                results.add(id + ": " + level + " (" + entry.getKey().getPriorityScore() + ")");
            } catch (ExecutionException e) {
                results.add(id + ": priority could not be calculated - " + e.getCause().getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                results.add("Priority calculation was interrupted.");
                break;
            }
        }
        incidentManager.saveIncidents();
        return results;
    }

    // (c) Searches for suitable teams for every pending incident at the same time
    public Map<Incident, List<RescueTeam>> searchTeamsForPendingIncidents() {
        List<RescueTeam> teams = teamManager.getAllTeams();
        Map<Incident, Future<List<RescueTeam>>> futures = new LinkedHashMap<>();
        for (Incident incident : incidentManager.getPendingIncidents()) {
            futures.put(incident, pool.submit(new TeamSearchTask(incident, teams, teamMatcher)));
        }

        Map<Incident, List<RescueTeam>> results = new LinkedHashMap<>();
        for (Map.Entry<Incident, Future<List<RescueTeam>>> entry : futures.entrySet()) {
            try {
                results.put(entry.getKey(), entry.getValue().get());
            } catch (ExecutionException e) {
                results.put(entry.getKey(), new ArrayList<>());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        return results;
    }

    // Stops the worker threads when the program closes
    public void shutdown() {
        pool.shutdown();
        try {
            if (!pool.awaitTermination(5, TimeUnit.SECONDS)) {
                pool.shutdownNow();
            }
        } catch (InterruptedException e) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}

