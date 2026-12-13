package WildLifeRescue.concurrency;

import WildLifeRescue.enums.AnimalType;
import WildLifeRescue.enums.Condition;
import WildLifeRescue.enums.LocationRisk;
import WildLifeRescue.exceptions.RescueException;
import WildLifeRescue.model.Incident;
import WildLifeRescue.model.Reporter;
import WildLifeRescue.service.IncidentManager;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

// A job that turns one incoming report (one line of the batch file) into a saved incident
public class ReportProcessingTask implements Runnable {

    private static final int COLUMN_COUNT = 11;

    private final String line;
    private final int lineNumber;
    private final IncidentManager incidentManager;
    private final List<String> results;

    public ReportProcessingTask(String line, int lineNumber, IncidentManager incidentManager, List<String> results) {
        this.line = line;
        this.lineNumber = lineNumber;
        this.incidentManager = incidentManager;
        this.results = results;
    }

    @Override
    public void run() {
        String threadName = Thread.currentThread().getName();
        try {
            String[] columns = line.split(",", -1);
            if (columns.length != COLUMN_COUNT) {
                throw new IllegalArgumentException("Expected " + COLUMN_COUNT + " columns but found " + columns.length + ".");
            }

            AnimalType animalType = AnimalType.fromString(columns[0]);
            Condition condition = Condition.fromString(columns[1]);
            String location = columns[2];
            LocationRisk locationRisk = LocationRisk.fromString(columns[3]);
            int numberOfAnimals = Integer.parseInt(columns[4].trim());
            boolean immediateDanger = parseYesNo(columns[5]);
            Set<String> specialRequirements = splitMultiValue(columns[6]);
            Set<String> requiredSkills = splitMultiValue(columns[7]);
            Reporter reporter = new Reporter(columns[8], columns[9], columns[10]);

            Incident incident = new Incident(incidentManager.generateNextId(), animalType, condition, location,
                    locationRisk, numberOfAnimals, immediateDanger, specialRequirements, requiredSkills, reporter);
            incidentManager.reportIncident(incident);

            String message = "[" + threadName + "] Line " + lineNumber + ": created " + incident.getIncidentId()
                    + " - " + incident.getPriorityLevel() + " (" + incident.getPriorityScore() + ")";
            System.out.println(message);
            results.add(message);

        } catch (RescueException | IllegalArgumentException e) {
            String message = "[" + threadName + "] Line " + lineNumber + ": rejected - " + e.getMessage();
            System.out.println(message);
            results.add(message);
        }
    }

    private static boolean parseYesNo(String value) {
        String cleaned = value.trim().toUpperCase();
        if (cleaned.equals("YES")) {
            return true;
        }
        if (cleaned.equals("NO")) {
            return false;
        }
        throw new IllegalArgumentException("Immediate danger must be YES or NO, but was '" + value.trim() + "'.");
    }

    private static Set<String> splitMultiValue(String value) {
        Set<String> items = new HashSet<>();
        for (String part : value.split(";")) {
            if (!part.isBlank()) {
                items.add(part.trim());
            }
        }
        return items;
    }
}