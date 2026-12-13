package WildLifeRescue.concurrency;

import WildLifeRescue.enums.PriorityLevel;
import WildLifeRescue.model.Incident;
import WildLifeRescue.service.PriorityCalculator;

import java.util.concurrent.Callable;

// A job that calculates the priority of one incident on a worker thread
public class PriorityTask implements Callable<PriorityLevel> {
    private final Incident incident;
    private final PriorityCalculator calculator;

    public PriorityTask(Incident incident, PriorityCalculator calculator) {
        this.incident = incident;
        this.calculator = calculator;
    }

    @Override
    public PriorityLevel call() throws Exception {
        PriorityLevel level = calculator.assess(incident);
        System.out.println("[" + Thread.currentThread().getName() + "] Assessed "
                + incident.getIncidentId() + ": " + level + " (" + incident.getPriorityScore() + ")");
        return level;
    }
}