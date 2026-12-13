package WildLifeRescue.concurrency;

import WildLifeRescue.model.Incident;
import WildLifeRescue.model.RescueTeam;
import WildLifeRescue.service.TeamMatcher;

import java.util.List;
import java.util.concurrent.Callable;

// A job that finds the suitable teams for one pending incident on a worker thread
public class TeamSearchTask implements Callable<List<RescueTeam>> {
    private final Incident incident;
    private final List<RescueTeam> teams;
    private final TeamMatcher matcher;

    public TeamSearchTask(Incident incident, List<RescueTeam> teams, TeamMatcher matcher) {
        this.incident = incident;
        this.teams = teams;
        this.matcher = matcher;
    }

    @Override
    public List<RescueTeam> call() {
        List<RescueTeam> suitable = matcher.findSuitableTeams(incident, teams);
        System.out.println("[" + Thread.currentThread().getName() + "] Searched teams for "
                + incident.getIncidentId() + ": " + suitable.size() + " suitable");
        return suitable;
    }
}