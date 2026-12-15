package WildLifeRescue.ui;

import WildLifeRescue.concurrency.ConcurrentProcessor;
import WildLifeRescue.enums.AnimalType;
import WildLifeRescue.enums.Condition;
import WildLifeRescue.enums.IncidentStatus;
import WildLifeRescue.enums.LocationRisk;
import WildLifeRescue.enums.TeamStatus;
import WildLifeRescue.exceptions.InvalidAnimalTypeException;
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
    private static final String BATCH_FILE = "data/new_reports.csv";

    private final Scanner sc = new Scanner(System.in);
    private final IncidentManager incidentManager;
    private final TeamManager teamManager;
    private final AssignmentService assignmentService;
    private final ReportGenerator reportGenerator;
    private final ConcurrentProcessor concurrentProcessor;

    public ConsoleMenu(IncidentManager incidentManager, TeamManager teamManager,
                       AssignmentService assignmentService, ReportGenerator reportGenerator,
                       ConcurrentProcessor concurrentProcessor) {
        this.incidentManager = incidentManager;
        this.teamManager = teamManager;
        this.assignmentService = assignmentService;
        this.concurrentProcessor = concurrentProcessor;
        this.reportGenerator = reportGenerator;
    }

    // ======================= ROLE MENU =======================

    // The role menu interface
    public void start() {
        while (true) {
            System.out.println();
            System.out.println("-------URBAN WILDLIFE RESCUE------------");
            System.out.println();
            System.out.println("Choose your role.");
            System.out.println("1. Reporter");
            System.out.println("2. Rescue Coordinator");
            System.out.println("3. Rescue Team");
            System.out.println("4. Exit");
            System.out.println();
            int choice = readInt("Enter a number(1-4) - ", 1, 4);

            switch (choice) {
                case 1 -> reporterMenu();
                case 2 -> coordinatorMenu();
                case 3 -> rescueTeamMenu();
                case 4 -> {
                    System.out.println("Exiting the program. Have a nice day!");
                    return;
                }
            }
        }
    }

    // ======================= REPORTER =======================

    // Reporter menu interface
    private void reporterMenu() {
        while (true) {
            System.out.println();
            System.out.println("---------Reporter-------------");
            System.out.println("1. Report an incident.");
            System.out.println("2. Go back.");
            int choice = readInt("Choose a task to be performed - ", 1, 2);

            switch (choice) {
                case 1 -> {
                    reportIncident();
                    pause();
                }
                case 2 -> {
                    return;
                }
            }
        }
    }

    // Use case: Report Incident (priority is assessed automatically when it is saved)
    private void reportIncident() {
        System.out.println();
        System.out.println("-------------Report Incident-----------------");
        AnimalType animalType = readAnimalType("Animal type (bird, reptile, mammal) - ");
        Condition condition = chooseOption("Condition of the animal:", Condition.values());
        String location = requiredRead("Approximate location - ", "Location");
        LocationRisk locationRisk = chooseOption("Location / environmental risk:", LocationRisk.values());
        int numberOfAnimals = readInt("Number of animals (1-100) - ", 1, 100);
        boolean immediateDanger = readYesNo("Is the animal in immediate danger? (y/n) - ");
        Set<String> specialRequirements = readList("Special equipment needed, separated by ; (Enter for none) - ");
        Set<String> requiredSkills = readList("Rescue skills needed, separated by ; (Enter for none) - ");

        System.out.println();
        System.out.println("Your contact details");
        String name = requiredRead("Name - ", "Name");
        String phone = readPhoneNumber("Contact number (10 digits) - ");
        String email = readEmail("Email (optional, press Enter to skip) - ");

        try {
            Reporter reporter = new Reporter(name, phone, email);
            Incident incident = new Incident(incidentManager.generateNextId(), animalType, condition,
                    location, locationRisk, numberOfAnimals, immediateDanger,
                    specialRequirements, requiredSkills, reporter);
            incidentManager.reportIncident(incident);

            System.out.println();
            System.out.println("Incident " + incident.getIncidentId() + " reported successfully.");
            System.out.println("Priority: " + incident.getPriorityLevel()
                    + " (score " + incident.getPriorityScore() + ")");
        } catch (RescueException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // ======================= RESCUE COORDINATOR =======================

    // Rescue coordinator menu interface
    private void coordinatorMenu() {
        while (true) {
            System.out.println();
            System.out.println("---------Rescue Coordinator-------------");
            System.out.println("1. View pending incidents.");
            System.out.println("2. View incident details.");
            System.out.println("3. Assign a rescue team.");
            System.out.println("4. Register a rescue team.");
            System.out.println("5. View all rescue teams.");
            System.out.println("6. Import incident reports from file.");
            System.out.println("7. Recalculate all priorities.");
            System.out.println("8. Suggest teams for all pending incidents.");
            System.out.println("9. Generate rescue report.");
            System.out.println("10. Go back.");
            int choice = readInt("Choose a task to be performed - ", 1, 10);

            switch (choice) {
                case 1 -> viewPendingIncidents();
                case 2 -> viewIncidentDetails();
                case 3 -> assignRescueTeam();
                case 4 -> registerRescueTeam();
                case 5 -> viewAllTeams();
                case 6 -> importReports();
                case 7 -> recalculatePriorities();
                case 8 -> suggestTeamsForPending();
                case 9 -> generateRescueReport();
                case 10 -> {
                    return;
                }
            }
            pause();
        }
    }

    // Pending incidents, highest priority first
    private void viewPendingIncidents() {
        System.out.println();
        System.out.println("-------------Pending Incidents-----------------");
        printIncidents(incidentManager.getPendingIncidents(), "There are no pending incidents.");
    }

    // Use case: View Incident
    private void viewIncidentDetails() {
        System.out.println();
        System.out.println("-------------Incident Details-----------------");
        try {
            Incident incident = incidentManager.findIncident(requiredRead("Incident ID - ", "Incident ID"));
            System.out.println(incident.getDetails());
        } catch (RescueException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // Use case: Assign Rescue Team (includes Search Available Teams, extended by Pending Assignment)
    private void assignRescueTeam() {
        System.out.println();
        System.out.println("-------------Assign Rescue Team-----------------");
        List<Incident> pending = incidentManager.getPendingIncidents();
        if (pending.isEmpty()) {
            System.out.println("There are no pending incidents.");
            return;
        }
        printIncidents(pending, "");

        try {
            String incidentId = requiredRead("Incident ID to assign - ", "Incident ID");
            List<RescueTeam> suitableTeams = assignmentService.searchAvailableTeams(incidentId);

            if (suitableTeams.isEmpty()) {
                System.out.println(assignmentService.placeInPendingAssignment(incidentId));
                return;
            }

            System.out.println("Suitable teams (most suitable first):");
            for (RescueTeam team : suitableTeams) {
                System.out.println("  " + team);
            }

            String teamId = requiredRead("Team ID to assign - ", "Team ID");
            if (!readYesNo("Assign team " + teamId + " to incident " + incidentId + "? (y/n) - ")) {
                System.out.println("Assignment cancelled.");
                return;
            }
            assignmentService.assignTeam(incidentId, teamId);
            System.out.println("Team " + teamId + " assigned to incident " + incidentId + ".");
        } catch (RescueException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // Use case: Register Rescue Team
    private void registerRescueTeam() {
        System.out.println();
        System.out.println("-------------Register Rescue Team-----------------");
        String teamId = requiredRead("Team ID - ", "Team ID");
        if (teamManager.teamExists(teamId)) {
            System.out.println("Error: team " + teamId + " already exists.");
            return;
        }
        List<String> members = new ArrayList<>(readRequiredList("Team members, separated by ; - ", "Team members"));
        Set<AnimalType> animalCategories = readAnimalCategories(
                "Animal categories, separated by ; (bird, reptile, mammal) - ");
        Set<String> skills = readList("Rescue skills, separated by ; (Enter for none) - ");
        Set<String> equipment = readList("Equipment, separated by ; (Enter for none) - ");
        int maxIncidents = readInt("Maximum simultaneous incidents (1-20) - ", 1, 20);

        try {
            RescueTeam team = new RescueTeam(teamId, members, animalCategories, skills, equipment, maxIncidents);
            teamManager.registerTeam(team);
            System.out.println("Team registered: " + team);
        } catch (RescueException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private void viewAllTeams() {
        System.out.println();
        System.out.println("-------------Rescue Teams-----------------");
        List<RescueTeam> teams = teamManager.getAllTeams();
        if (teams.isEmpty()) {
            System.out.println("No teams registered.");
        }
        for (RescueTeam team : teams) {
            System.out.println("  " + team);
        }
    }

    // Concurrent: each report in the file is processed by its own thread
    private void importReports() {
        System.out.println();
        System.out.println("-------------Import Incident Reports-----------------");
        try {
            List<String> results = concurrentProcessor.processIncomingReports(BATCH_FILE);
            for (String result : results) {
                System.out.println("  " + result);
            }
            System.out.println(results.size() + " reports processed in parallel.");
        } catch (RescueException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // Concurrent: each incident's priority is calculated by its own thread
    private void recalculatePriorities() {
        System.out.println();
        System.out.println("-------------Recalculate Priorities-----------------");
        try {
            List<String> results = concurrentProcessor.calculatePriorities(incidentManager.getAllIncidents());
            for (String result : results) {
                System.out.println("  " + result);
            }
            System.out.println(results.size() + " priorities calculated in parallel.");
        } catch (RescueException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // Concurrent: the team search for each pending incident runs in its own thread
    private void suggestTeamsForPending() {
        System.out.println();
        System.out.println("-------------Suggested Teams-----------------");
        Map<Incident, List<RescueTeam>> results = concurrentProcessor.searchTeamsForPendingIncidents();
        if (results.isEmpty()) {
            System.out.println("There are no pending incidents.");
            return;
        }
        for (Map.Entry<Incident, List<RescueTeam>> entry : results.entrySet()) {
            Incident incident = entry.getKey();
            List<String> teamIds = new ArrayList<>();
            for (RescueTeam team : entry.getValue()) {
                teamIds.add(team.getTeamId());
            }
            String teams = teamIds.isEmpty() ? "no suitable team (stays pending)" : String.join(", ", teamIds);
            System.out.println("  " + incident.getIncidentId() + " (" + incident.getPriorityLevel() + "): " + teams);
        }
        System.out.println(results.size() + " incidents searched in parallel.");
    }

    // Use case: Generate Rescue Report
    private void generateRescueReport() {
        System.out.println();
        String report = reportGenerator.generate(incidentManager.getAllIncidents());
        System.out.println(report);
        if (readYesNo("Save this report to a file? (y/n) - ")) {
            try {
                Path file = reportGenerator.saveReport(report);
                System.out.println("Report saved to " + file);
            } catch (RescueException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    // ======================= RESCUE TEAM =======================

    // Rescue team menu interface (the team enters its ID once)
    private void rescueTeamMenu() {
        RescueTeam team;
        try {
            team = teamManager.findTeam(requiredRead("Enter your team ID - ", "Team ID"));
        } catch (RescueException e) {
            System.out.println("Error: " + e.getMessage());
            return;
        }

        while (true) {
            System.out.println();
            System.out.println("---------Rescue Team " + team.getTeamId() + "-------------");
            System.out.println("1. View my assigned incidents.");
            System.out.println("2. Update incident status.");
            System.out.println("3. Update my team status.");
            System.out.println("4. Go back.");
            int choice = readInt("Choose a task to be performed - ", 1, 4);

            switch (choice) {
                case 1 -> viewMyIncidents(team);
                case 2 -> updateIncidentStatus(team);
                case 3 -> updateTeamStatus(team);
                case 4 -> {
                    return;
                }
            }
            pause();
        }
    }

    private void viewMyIncidents(RescueTeam team) {
        System.out.println();
        System.out.println("-------------Incidents assigned to " + team.getTeamId() + "-----------------");
        printIncidents(incidentManager.getIncidentsForTeam(team.getTeamId()), "You have no assigned incidents.");
    }

    // Use case: Update Incident Status (a team can only update its own incidents)
    private void updateIncidentStatus(RescueTeam team) {
        System.out.println();
        System.out.println("-------------Update Incident Status-----------------");
        List<Incident> myIncidents = incidentManager.getIncidentsForTeam(team.getTeamId());
        if (myIncidents.isEmpty()) {
            System.out.println("You have no assigned incidents.");
            return;
        }
        printIncidents(myIncidents, "");

        try {
            Incident incident = incidentManager.findIncident(requiredRead("Incident ID - ", "Incident ID"));
            if (!myIncidents.contains(incident)) {
                System.out.println("Error: incident " + incident.getIncidentId() + " is not assigned to your team.");
                return;
            }
            System.out.println("Current status: " + incident.getStatus());
            IncidentStatus newStatus = chooseOption("New status:",
                    new IncidentStatus[]{IncidentStatus.IN_PROGRESS, IncidentStatus.COMPLETED});

            incidentManager.updateStatus(incident.getIncidentId(), newStatus);
            if (newStatus == IncidentStatus.COMPLETED) {
                teamManager.saveTeams(); // the team's workload went down, so save the teams too
            }
            System.out.println("Incident " + incident.getIncidentId() + " is now " + newStatus + ".");
        } catch (RescueException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private void updateTeamStatus(RescueTeam team) {
        System.out.println();
        System.out.println("-------------Update Team Status-----------------");
        System.out.println("Current status: " + team.getStatus());
        TeamStatus newStatus = chooseOption("New status:",
                new TeamStatus[]{TeamStatus.AVAILABLE, TeamStatus.UNAVAILABLE});
        try {
            teamManager.updateTeamStatus(team.getTeamId(), newStatus);
            System.out.println("Team " + team.getTeamId() + " is now " + newStatus + ".");
        } catch (RescueException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // ======================= HELPERS =======================

    // Shows a prompt and returns the user's input, trimmed
    private String readLine(String prompt) {
        System.out.print(prompt);
        String line = sc.nextLine();
        return line.trim();
    }

    // Keeps asking until the user enters a whole number from min to max
    private int readInt(String prompt, int min, int max) {
        while (true) {
            String text = readLine(prompt);
            try {
                int num = Integer.parseInt(text);
                if (num >= min && num <= max) {
                    return num;
                }
            } catch (NumberFormatException e) {
                // not a number, so fall through and ask again
            }
            System.out.println("Please enter a number from " + min + " to " + max + ".");
        }
    }

    // Waits until the user presses Enter, so results stay on screen
    private void pause() {
        System.out.print("\nPress Enter to continue.....");
        sc.nextLine();
    }

    // Keeps asking until the user enters yes/y or no/n
    private boolean readYesNo(String prompt) {
        while (true) {
            String input = readLine(prompt).toLowerCase();
            if (input.equals("yes") || input.equals("y")) {
                return true;
            } else if (input.equals("no") || input.equals("n")) {
                return false;
            }
            System.out.println("Please enter yes/y or no/n");
        }
    }

    // Generic: shows any array of options as a numbered list and returns the chosen one
    private <E> E chooseOption(String title, E[] options) {
        System.out.println(title);
        for (int i = 0; i < options.length; i++) {
            System.out.println((i + 1) + ". " + options[i]);
        }
        int choice = readInt("Choose an option (1-" + options.length + ") - ", 1, options.length);
        return options[choice - 1];
    }

    // Keeps asking until a valid animal type is entered
    private AnimalType readAnimalType(String prompt) {
        while (true) {
            String animalType = readLine(prompt);
            try {
                return AnimalType.fromString(animalType);
            } catch (InvalidAnimalTypeException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    // Keeps asking until at least one animal category is entered and all of them are valid
    private Set<AnimalType> readAnimalCategories(String prompt) {
        while (true) {
            Set<String> names = readRequiredList(prompt, "Animal categories");
            Set<AnimalType> categories = new HashSet<>();
            try {
                for (String name : names) {
                    categories.add(AnimalType.fromString(name));
                }
                return categories;
            } catch (InvalidAnimalTypeException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    // Keeps asking until the field is not empty
    private String requiredRead(String prompt, String field) {
        while (true) {
            String input = readLine(prompt);
            if (!input.isEmpty()) {
                return input;
            }
            System.out.println(field + " cannot be empty.");
        }
    }

    // Keeps asking until the user enters exactly 10 digits
    private String readPhoneNumber(String prompt) {
        while (true) {
            String input = readLine(prompt);
            if (input.length() == 10 && input.chars().allMatch(Character::isDigit)) {
                return input;
            }
            System.out.println("Contact number must be exactly 10 digits.");
        }
    }

    // Email is optional: empty is allowed, otherwise it must contain @
    private String readEmail(String prompt) {
        while (true) {
            String email = readLine(prompt);
            if (email.isBlank() || email.contains("@")) {
                return email;
            }
            System.out.println("Enter a valid email or press Enter to skip.");
        }
    }

    // Splits input like "ladder; animal carrier" into a set, ignoring blanks
    private Set<String> readList(String prompt) {
        Set<String> values = new LinkedHashSet<>();
        String input = readLine(prompt);
        for (String part : input.split(";")) {
            if (!part.isBlank()) {
                values.add(part.trim());
            }
        }
        return values;
    }

    // Same as readList, but keeps asking until at least one value is entered
    private Set<String> readRequiredList(String prompt, String field) {
        while (true) {
            Set<String> values = readList(prompt);
            if (!values.isEmpty()) {
                return values;
            }
            System.out.println(field + " cannot be empty.");
        }
    }

    // Prints a list of incidents, or a message if there are none
    private void printIncidents(List<Incident> incidents, String emptyMessage) {
        if (incidents.isEmpty()) {
            System.out.println(emptyMessage);
        }
        for (Incident incident : incidents) {
            System.out.println("  " + incident);
        }
    }
}