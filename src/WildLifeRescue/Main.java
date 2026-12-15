package WildLifeRescue;

import WildLifeRescue.concurrency.ConcurrentProcessor;
import WildLifeRescue.exceptions.DataFileException;
import WildLifeRescue.repository.IncidentCsvRepository;
import WildLifeRescue.repository.TeamCsvRepository;
import WildLifeRescue.service.AssignmentService;
import WildLifeRescue.service.IncidentManager;
import WildLifeRescue.service.PriorityCalculator;
import WildLifeRescue.service.ReportGenerator;
import WildLifeRescue.service.TeamManager;
import WildLifeRescue.service.TeamMatcher;
import WildLifeRescue.ui.ConsoleMenu;

import java.util.ArrayList;
import java.util.List;

public class Main {

    public static void main(String[] args) {
        // 1. Repositories
        TeamCsvRepository teamRepository = new TeamCsvRepository("data/teams.csv");
        IncidentCsvRepository incidentRepository = new IncidentCsvRepository("data/incidents.csv");

        // 2. Stateless helpers
        PriorityCalculator priorityCalculator = new PriorityCalculator();
        TeamMatcher teamMatcher = new TeamMatcher();

        // 3. Managers
        TeamManager teamManager = new TeamManager(teamRepository);
        IncidentManager incidentManager = new IncidentManager(incidentRepository, priorityCalculator);

        // 4. Services that use the managers
        AssignmentService assignmentService = new AssignmentService(incidentManager, teamManager, teamMatcher);
        ReportGenerator reportGenerator = new ReportGenerator("reports");
        ConcurrentProcessor processor = new ConcurrentProcessor(incidentManager, teamManager,
                priorityCalculator, teamMatcher);

        // 5. Load data: teams first, because incidents are linked to teams
        try {
            teamManager.loadTeams();
            incidentManager.loadIncidents(teamManager.getAllTeams());
        } catch (DataFileException e) {
            System.out.println("Could not load data: " + e.getMessage());
            System.out.println("The program will now close.");
            processor.shutdown();
            return;
        }

        // 6. Show what was loaded and any rows that were skipped
        List<String> warnings = new ArrayList<>(teamManager.getLoadWarnings());
        warnings.addAll(incidentManager.getLoadWarnings());
        System.out.println("Loaded " + teamManager.getAllTeams().size() + " teams and "
                + incidentManager.getAllIncidents().size() + " incidents.");
        if (!warnings.isEmpty()) {
            System.out.println(warnings.size() + " problem(s) found while loading:");
            for (String warning : warnings) {
                System.out.println("  - " + warning);
            }
        }

        // 7. Start the menu; 8. always stop the thread pool when it ends
        ConsoleMenu menu = new ConsoleMenu(incidentManager, teamManager, assignmentService,
                reportGenerator, processor);
        try {
            menu.start();
        } finally {
            processor.shutdown();
        }
    }
}