package WildLifeRescue.ui;

import WildLifeRescue.concurrency.ConcurrentProcessor;
import WildLifeRescue.enums.AnimalType;
import WildLifeRescue.enums.Condition;
import WildLifeRescue.enums.IncidentStatus;
import WildLifeRescue.enums.LocationRisk;
import WildLifeRescue.enums.TeamStatus;
import WildLifeRescue.exceptions.RescueException;
import WildLifeRescue.model.Incident;
import WildLifeRescue.model.Reporter;
import WildLifeRescue.model.RescueTeam;
import WildLifeRescue.service.AssignmentService;
import WildLifeRescue.service.IncidentManager;
import WildLifeRescue.service.ReportGenerator;
import WildLifeRescue.service.TeamManager;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.Set;

public class ConsoleMenu {

    private static final String DEFAULT_BATCH_FILE = "data/new_reports.csv";

    private final Scanner scanner = new Scanner(System.in);
    private final IncidentManager incidentManager;
    private final TeamManager teamManager;
    private final AssignmentService assignmentService;
    private final ReportGenerator reportGenerator;
    private final ConcurrentProcessor processor;

    public ConsoleMenu(IncidentManager incidentManager, TeamManager teamManager,
                       AssignmentService assignmentService, ReportGenerator reportGenerator,
                       ConcurrentProcessor processor) {
        this.incidentManager = incidentManager;
        this.teamManager = teamManager;
        this.assignmentService = assignmentService;
        this.reportGenerator = reportGenerator;
        this.processor = processor;
    }

    // Main loop: show the menu until the user chooses Exit
    public void start() {
        boolean running = true;
        while (running) {
            printMenu();
            int choice = readInt("Choose an option: ", 0, 13);
            System.out.println();
            switch (choice) {
                case 1 -> reportIncident();
                case 2 -> viewPendingIncidents();
                case 3 -> viewIncidentDetails();
                case 4 -> assignRescueTeam();
                case 5 -> registerRescueTeam();
                case 6 -> viewAllTeams();
                case 7 -> generateRescueReport();
                case 8 -> viewTeamIncidents();
                case 9 -> updateIncidentStatus();
                case 10 -> updateTeamStatus();
                case 11 -> processBatchReports();
                case 12 -> recalculatePriorities();
                case 13 -> findTeamsForAllPending();
                case 0 -> {
                    System.out.println("Goodbye.");
                    running = false;
                }
            }
            if (running) {
                pause();
            }
        }
    }

    private void printMenu() {
        System.out.println();
        System.out.println("===== URBAN WILDLIFE RESCUE =====");
        System.out.println("-- Reporter --");
        System.out.println(" 1. Report an incident");
        System.out.println("-- Rescue Coordinator --");
        System.out.println(" 2. View pending incidents (by priority)");
        System.out.println(" 3. View incident details");
        System.out.println(" 4. Assign a rescue team");
        System.out.println(" 5. Register a rescue team");
        System.out.println(" 6. View all rescue teams");
        System.out.println(" 7. Generate rescue report");
        System.out.println("-- Rescue Team --");
        System.out.println(" 8. View my assigned incidents");
        System.out.println(" 9. Update incident status");
        System.out.println("10. Update team status");
        System.out.println("-- Concurrent processing --");
        System.out.println("11. Process batch of incoming reports");
        System.out.println("12. Recalculate all priorities");
        System.out.println("13. Find teams for all pending incidents");
        System.out.println(" 0. Exit");
    }

    // ---------- 1. Report Incident ----------
    private void reportIncident() {
        System.out.println("--- Report an incident ---");
        try {
            AnimalType animalType = AnimalType.fromString(readLine("Animal type (bird, reptile, mammal): "));
            Condition condition = chooseOption("Condition:", Condition.values());
            String location = readLine("Approximate location: ");
            LocationRisk locationRisk = chooseOption("Location / environmental risk:", LocationRisk.values());
            int numberOfAnimals = readInt("Number of animals (1-100): ", 1, 100);
            boolean immediateDanger = readYesNo("Is the animal in immediate danger? (y/n): ");
            Set<String> specialRequirements = readSet("Special equipment needed, separated by ; (Enter for none): ");
            Set<String> requiredSkills = readSet("Rescue skills needed, separated by ; (Enter for none): ");

            String name = readLine("Your name: ");
            String phone = readLine("Your contact number (10 digits): ");
            String email = readLine("Your email (optional, Enter to skip): ");
            Reporter reporter = new Reporter(name, phone, email);

            Incident incident = new Incident(incidentManager.generateNextId(), animalType, condition, location,
                    locationRisk, numberOfAnimals, immediateDanger, specialRequirements, requiredSkills, reporter);
            incidentManager.reportIncident(incident);

            System.out.println("Incident " + incident.getIncidentId() + " reported. Priority: "
                    + incident.getPriorityLevel() + " (" + incident.getPriorityScore() + ")");
        } catch (RescueException | IllegalArgumentException e) {
            printError(e);
        }
    }

    // ---------- 2. View pending incidents ----------
    private void viewPendingIncidents() {
        System.out.println("--- Pending incidents (highest priority first) ---");
        printIncidents(incidentManager.getPendingIncidents(), "No pending incidents.");
    }

    // ---------- 3. View incident details ----------
    private void viewIncidentDetails() {
        try {
            Incident incident = incidentManager.findIncident(readLine("Incident ID: "));
            System.out.println(incident.getDetails());
        } catch (RescueException e) {
            printError(e);
        }
    }

    // ---------- 4. Assign Rescue Team (includes Search Available Teams, extended by Pending Assignment) ----------
    private void assignRescueTeam() {
        System.out.println("--- Assign a rescue team ---");
        List<Incident> pending = incidentManager.getPendingIncidents();
        if (pending.isEmpty()) {
            System.out.println("No pending incidents.");
            return;
        }
        printIncidents(pending, "");

        try {
            String incidentId = readLine("Incident ID to assign: ");
            List<RescueTeam> suitable = assignmentService.searchAvailableTeams(incidentId);

            if (suitable.isEmpty()) {
                System.out.println(assignmentService.placeInPendingAssignment(incidentId));
                return;
            }

            System.out.println("Suitable teams (most suitable first):");
            for (int i = 0; i < suitable.size(); i++) {
                System.out.println("  " + (i + 1) + ". " + suitable.get(i));
            }

            String teamChoice = readLine("Choose a team number from the list, or type a team ID: ");
            String teamId = teamIdFromChoice(teamChoice, suitable);

            if (!readYesNo("Assign team " + teamId + " to incident " + incidentId + "? (y/n): ")) {
                System.out.println("Assignment cancelled.");
                return;
            }
            assignmentService.assignTeam(incidentId, teamId);
            System.out.println("Team " + teamId + " assigned to incident " + incidentId + ".");
        } catch (RescueException | IllegalArgumentException e) {
            printError(e);
        }
    }

    // A number picks from the list; anything else is treated as a team ID
    private String teamIdFromChoice(String choice, List<RescueTeam> suitable) {
        try {
            int number = Integer.parseInt(choice.trim());
            if (number >= 1 && number <= suitable.size()) {
                return suitable.get(number - 1).getTeamId();
            }
        } catch (NumberFormatException e) {
            // not a number, so it is a team ID
        }
        return choice.trim();
    }

    // ---------- 5. Register Rescue Team ----------
    private void registerRescueTeam() {
        System.out.println("--- Register a rescue team ---");
        try {
            String teamId = readLine("Team ID: ");
            if (teamManager.teamExists(teamId)) {
                System.out.println("Error: team ID " + teamId.trim() + " already exists.");
                return;
            }
            List<String> members = new ArrayList<>(readSet("Team members, separated by ; : "));

            Set<AnimalType> animalCategories = new HashSet<>();
            for (String animal : readSet("Animal categories, separated by ; (bird, reptile, mammal): ")) {
                animalCategories.add(AnimalType.fromString(animal));
            }

            Set<String> skills = readSet("Rescue skills, separated by ; (Enter for none): ");
            Set<String> equipment = readSet("Equipment, separated by ; (Enter for none): ");
            int maxIncidents = readInt("Maximum simultaneous incidents (1-20): ", 1, 20);

            RescueTeam team = new RescueTeam(teamId, members, animalCategories, skills, equipment, maxIncidents);
            teamManager.registerTeam(team);
            System.out.println("Team registered: " + team);
        } catch (RescueException | IllegalArgumentException e) {
            printError(e);
        }
    }

    // ---------- 6. View all teams ----------
    private void viewAllTeams() {
        System.out.println("--- Rescue teams ---");
        List<RescueTeam> teams = teamManager.getAllTeams();
        if (teams.isEmpty()) {
            System.out.println("No teams registered.");
        }
        for (RescueTeam team : teams) {
            System.out.println("  " + team);
        }
    }

    // ---------- 7. Generate Rescue Report ----------
    private void generateRescueReport() {
        String report = reportGenerator.generate(incidentManager.getAllIncidents());
        System.out.println(report);
        if (readYesNo("Save this report to a file? (y/n): ")) {
            try {
                Path file = reportGenerator.saveReport(report);
                System.out.println("Report saved to " + file);
            } catch (RescueException e) {
                printError(e);
            }
        }
    }

    // ---------- 8. View incidents assigned to a team ----------
    private void viewTeamIncidents() {
        try {
            RescueTeam team = teamManager.findTeam(readLine("Your team ID: "));
            System.out.println("--- Active incidents for team " + team.getTeamId() + " ---");
            printIncidents(incidentManager.getIncidentsForTeam(team.getTeamId()), "No assigned incidents.");
        } catch (RescueException e) {
            printError(e);
        }
    }

    // ---------- 9. Update Incident Status ----------
    private void updateIncidentStatus() {
        try {
            Incident incident = incidentManager.findIncident(readLine("Incident ID: "));
            System.out.println("Current status: " + incident.getStatus());
            IncidentStatus newStatus = chooseOption("New status:",
                    new IncidentStatus[]{IncidentStatus.IN_PROGRESS, IncidentStatus.COMPLETED});

            incidentManager.updateStatus(incident.getIncidentId(), newStatus);
            if (newStatus == IncidentStatus.COMPLETED) {
                teamManager.saveTeams();   // the team's workload went down, so save the teams too
            }
            System.out.println("Incident " + incident.getIncidentId() + " is now " + newStatus + ".");
        } catch (RescueException e) {
            printError(e);
        }
    }

    // ---------- 10. Update Team Status ----------
    private void updateTeamStatus() {
        try {
            String teamId = readLine("Team ID: ");
            TeamStatus newStatus = chooseOption("New status:",
                    new TeamStatus[]{TeamStatus.AVAILABLE, TeamStatus.UNAVAILABLE});
            RescueTeam team = teamManager.updateTeamStatus(teamId, newStatus);
            System.out.println("Team updated: " + team);
        } catch (RescueException e) {
            printError(e);
        }
    }

    // ---------- 11. Concurrent: process a batch of incoming reports ----------
    private void processBatchReports() {
        String path = readLine("Batch file (Enter for " + DEFAULT_BATCH_FILE + "): ");
        if (path.isEmpty()) {
            path = DEFAULT_BATCH_FILE;
        }
        try {
            System.out.println("Processing reports concurrently...");
            List<String> results = processor.processIncomingReports(path);
            int created = 0;
            for (String result : results) {
                if (result.contains("created")) {
                    created++;
                }
            }
            System.out.println("Done: " + created + " created, " + (results.size() - created) + " rejected.");
        } catch (RescueException e) {
            printError(e);
        }
    }

    // ---------- 12. Concurrent: recalculate all priorities ----------
    private void recalculatePriorities() {
        try {
            System.out.println("Recalculating priorities concurrently...");
            List<String> results = processor.calculatePriorities(incidentManager.getAllIncidents());
            System.out.println("Results:");
            for (String result : results) {
                System.out.println("  " + result);
            }
        } catch (RescueException e) {
            printError(e);
        }
    }

    // ---------- 13. Concurrent: find teams for all pending incidents ----------
    private void findTeamsForAllPending() {
        System.out.println("Searching for teams concurrently...");
        Map<Incident, List<RescueTeam>> results = processor.searchTeamsForPendingIncidents();
        if (results.isEmpty()) {
            System.out.println("No pending incidents.");
            return;
        }
        System.out.println("Results (highest priority first):");
        for (Map.Entry<Incident, List<RescueTeam>> entry : results.entrySet()) {
            Incident incident = entry.getKey();
            List<String> teamIds = new ArrayList<>();
            for (RescueTeam team : entry.getValue()) {
                teamIds.add(team.getTeamId());
            }
            String teams = teamIds.isEmpty() ? "no suitable team - remains pending" : String.join(", ", teamIds);
            System.out.println("  " + incident.getIncidentId() + " (" + incident.getPriorityLevel() + "): " + teams);
        }
    }

    // ---------- Input helpers (all input is read with nextLine) ----------

    private String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    private int readInt(String prompt, int min, int max) {
        while (true) {
            String input = readLine(prompt);
            try {
                int value = Integer.parseInt(input);
                if (value >= min && value <= max) {
                    return value;
                }
            } catch (NumberFormatException e) {
                // not a number: fall through and ask again
            }
            System.out.println("Please enter a whole number from " + min + " to " + max + ".");
        }
    }

    private boolean readYesNo(String prompt) {
        while (true) {
            String input = readLine(prompt).toLowerCase();
            if (input.equals("y") || input.equals("yes")) {
                return true;
            }
            if (input.equals("n") || input.equals("no")) {
                return false;
            }
            System.out.println("Please enter y or n.");
        }
    }

    // Shows numbered options and returns the one chosen
    private <E> E chooseOption(String title, E[] options) {
        System.out.println(title);
        for (int i = 0; i < options.length; i++) {
            System.out.println("  " + (i + 1) + ". " + options[i]);
        }
        int choice = readInt("Choose 1-" + options.length + ": ", 1, options.length);
        return options[choice - 1];
    }

    // Reads values separated by ; and returns them without blanks, in the order typed
    private Set<String> readSet(String prompt) {
        Set<String> values = new LinkedHashSet<>();
        for (String part : readLine(prompt).split(";")) {
            if (!part.isBlank()) {
                values.add(part.trim());
            }
        }
        return values;
    }

    private void printIncidents(List<Incident> incidents, String emptyMessage) {
        if (incidents.isEmpty()) {
            System.out.println(emptyMessage);
            return;
        }
        for (Incident incident : incidents) {
            System.out.println("  " + incident);
        }
    }

    private void printError(Exception e) {
        System.out.println("Error: " + e.getMessage());
    }

    private void pause() {
        System.out.print("\nPress Enter to continue...");
        scanner.nextLine();
    }
}