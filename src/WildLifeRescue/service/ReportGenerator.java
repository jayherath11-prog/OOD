package WildLifeRescue.service;

import WildLifeRescue.enums.IncidentStatus;
import WildLifeRescue.enums.PriorityLevel;
import WildLifeRescue.exceptions.DataFileException;
import WildLifeRescue.model.Incident;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class ReportGenerator {

    private static final DateTimeFormatter DISPLAY_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private static final String LINE = "------------------------------------------------------------";

    private final Path reportFolder;

    public ReportGenerator(String reportFolder) {
        this.reportFolder = Path.of(reportFolder);
    }

    // Builds the text of the completed and pending incidents report
    public String generate(List<Incident> incidents) {
        List<Incident> completed = new ArrayList<>();
        List<Incident> pending = new ArrayList<>();
        int active = 0;

        for (Incident incident : incidents) {
            if (incident.getStatus() == IncidentStatus.COMPLETED) {
                completed.add(incident);
            } else if (incident.getStatus() == IncidentStatus.PENDING_ASSIGNMENT) {
                pending.add(incident);
            } else {
                active++;
            }
        }

        // Pending incidents: highest priority first
        pending.sort(Comparator.comparingInt(Incident::getPriorityScore).reversed()
                .thenComparing(Incident::getIncidentId));
        completed.sort(Comparator.comparing(Incident::getIncidentId));

        StringBuilder report = new StringBuilder();
        report.append("URBAN WILDLIFE RESCUE - INCIDENT REPORT\n");
        report.append("Generated: ").append(LocalDateTime.now().format(DISPLAY_TIME)).append("\n");
        report.append(LINE).append("\n");

        report.append("SUMMARY\n");
        report.append("Total incidents:          ").append(incidents.size()).append("\n");
        report.append("Completed:                ").append(completed.size()).append("\n");
        report.append("Pending assignment:       ").append(pending.size()).append("\n");
        report.append("Assigned / in progress:   ").append(active).append("\n");

        Map<PriorityLevel, Integer> pendingByPriority = countByPriority(pending);
        report.append("Pending by priority:      ");
        for (PriorityLevel level : PriorityLevel.values()) {
            report.append(level).append(" ").append(pendingByPriority.get(level)).append("  ");
        }
        report.append("\n").append(LINE).append("\n");

        report.append("PENDING INCIDENTS (highest priority first)\n");
        appendIncidents(report, pending);
        report.append(LINE).append("\n");

        report.append("COMPLETED INCIDENTS\n");
        appendIncidents(report, completed);
        report.append(LINE).append("\n");

        return report.toString();
    }

    // Saves the report to a new file in the reports folder and returns the file's path
    public Path saveReport(String report) throws DataFileException {
        Path file = reportFolder.resolve("rescue_report_" + LocalDateTime.now().format(FILE_TIME) + ".txt");
        try {
            Files.createDirectories(reportFolder);
            try (BufferedWriter writer = Files.newBufferedWriter(file)) {
                writer.write(report);
            }
        } catch (IOException e) {
            throw new DataFileException("Could not save report to " + file, e);
        }
        return file;
    }

    private void appendIncidents(StringBuilder report, List<Incident> incidents) {
        if (incidents.isEmpty()) {
            report.append("  None\n");
            return;
        }
        for (Incident incident : incidents) {
            report.append("  ").append(incident).append("\n");
        }
    }

    private Map<PriorityLevel, Integer> countByPriority(List<Incident> incidents) {
        Map<PriorityLevel, Integer> counts = new EnumMap<>(PriorityLevel.class);
        for (PriorityLevel level : PriorityLevel.values()) {
            counts.put(level, 0);
        }
        for (Incident incident : incidents) {
            if (incident.getPriorityLevel() != null) {
                counts.merge(incident.getPriorityLevel(), 1, Integer::sum);
            }
        }
        return counts;
    }
}
