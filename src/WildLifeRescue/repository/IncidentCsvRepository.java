package WildLifeRescue.repository;

import WildLifeRescue.enums.AnimalType;
import WildLifeRescue.enums.Condition;
import WildLifeRescue.enums.IncidentStatus;
import WildLifeRescue.enums.LocationRisk;
import WildLifeRescue.exceptions.DataFileException;
import WildLifeRescue.exceptions.InvalidAnimalTypeException;
import WildLifeRescue.exceptions.InvalidCsvDataException;
import WildLifeRescue.exceptions.InvalidPriorityException;
import WildLifeRescue.exceptions.InvalidReporterException;
import WildLifeRescue.exceptions.MissingLocationException;
import WildLifeRescue.model.Incident;
import WildLifeRescue.model.Reporter;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class IncidentCsvRepository extends AbstractCsvRepository<Incident> {

    private static final int COLUMN_COUNT = 15;

    // Incident ID -> assigned team ID, filled while loading so IncidentManager can reconnect the real teams
    private final Map<String, String> assignedTeamIds = new HashMap<>();

    public IncidentCsvRepository(String path) {
        super(path);
    }

    // Clears the old team links, then uses the shared loading logic from the parent class
    @Override
    public synchronized List<Incident> loadFile() throws DataFileException {
        assignedTeamIds.clear();
        return super.loadFile();
    }

    // Returns the team ID saved for an incident, or null if it has none
    public synchronized String getAssignedTeamId(String incidentId) {
        return assignedTeamIds.get(incidentId);
    }

    @Override
    protected String getHeader() {
        return "incidentId,animalType,condition,location,locationRisk,numberOfAnimals,immediateDanger,"
                + "specialRequirements,requiredSkills,reporterName,reporterPhone,reporterEmail,"
                + "priorityScore,status,assignedTeamId";
    }

    @Override
    protected String getId(Incident incident) {
        return incident.getIncidentId();
    }

    // Converts one incident into one CSV line, in the same column order as the header
    @Override
    protected String toCsvLine(Incident incident) {
        Reporter reporter = incident.getReporter();
        String teamId = (incident.getAssignedTeam() == null) ? "" : incident.getAssignedTeam().getTeamId();

        return incident.getIncidentId() + ","
                + incident.getAnimalType().name() + ","
                + incident.getCondition().name() + ","
                + removeCommas(incident.getLocation()) + ","
                + incident.getLocationRisk().name() + ","
                + incident.getNumberOfAnimals() + ","
                + (incident.isImmediateDanger() ? "YES" : "NO") + ","
                + joinMultiValue(incident.getSpecialRequirements()) + ","
                + joinMultiValue(incident.getRequiredSkills()) + ","
                + removeCommas(reporter.getName()) + ","
                + reporter.getContactNumber() + ","
                + removeCommas(reporter.getEmail()) + ","
                + incident.getPriorityScore() + ","
                + incident.getStatus().name() + ","
                + teamId;
    }

    // Converts one CSV line into an Incident; any problem becomes an InvalidCsvDataException with the line number
    @Override
    protected Incident parseLine(String line, int lineNumber) throws InvalidCsvDataException {
        String[] columns = line.split(",", -1);
        if (columns.length != COLUMN_COUNT) {
            throw new InvalidCsvDataException(lineNumber,
                    "Expected " + COLUMN_COUNT + " columns but found " + columns.length + ".");
        }

        try {
            String incidentId = columns[0].trim();
            AnimalType animalType = AnimalType.fromString(columns[1]);
            Condition condition = Condition.fromString(columns[2]);
            String location = columns[3];
            LocationRisk locationRisk = LocationRisk.fromString(columns[4]);
            int numberOfAnimals = Integer.parseInt(columns[5].trim());
            boolean immediateDanger = parseYesNo(columns[6], lineNumber);
            Set<String> specialRequirements = new HashSet<>(splitMultiValue(columns[7]));
            Set<String> requiredSkills = new HashSet<>(splitMultiValue(columns[8]));
            Reporter reporter = new Reporter(columns[9], columns[10], columns[11]);
            int priorityScore = Integer.parseInt(columns[12].trim());
            IncidentStatus status = IncidentStatus.fromString(columns[13]);
            String teamId = columns[14].trim();

            checkTeamMatchesStatus(status, teamId, lineNumber);

            Incident incident = new Incident(incidentId, animalType, condition, location, locationRisk,
                    numberOfAnimals, immediateDanger, specialRequirements, requiredSkills, reporter,
                    priorityScore, status);

            if (!teamId.isEmpty()) {
                // putIfAbsent: if the ID is a duplicate, keep the first row's team, the same row loadAll keeps
                assignedTeamIds.putIfAbsent(incident.getIncidentId(), teamId);
            }
            return incident;

        } catch (InvalidAnimalTypeException | InvalidPriorityException | MissingLocationException
                 | InvalidReporterException | IllegalArgumentException e) {
            // IllegalArgumentException also covers NumberFormatException and invalid statuses
            throw new InvalidCsvDataException(lineNumber, e.getMessage());
        }
    }

    // Converts "YES"/"NO" into true/false
    private static boolean parseYesNo(String value, int lineNumber) throws InvalidCsvDataException {
        String cleaned = value.trim().toUpperCase();
        if (cleaned.equals("YES")) {
            return true;
        }
        if (cleaned.equals("NO")) {
            return false;
        }
        throw new InvalidCsvDataException(lineNumber, "Immediate danger must be YES or NO, but was '" + value.trim() + "'.");
    }

    // Pending incidents must have no team; assigned and in-progress incidents must have one
    private static void checkTeamMatchesStatus(IncidentStatus status, String teamId, int lineNumber)
            throws InvalidCsvDataException {
        if (status == IncidentStatus.PENDING_ASSIGNMENT && !teamId.isEmpty()) {
            throw new InvalidCsvDataException(lineNumber, "A pending incident cannot have an assigned team.");
        }
        if ((status == IncidentStatus.ASSIGNED || status == IncidentStatus.IN_PROGRESS) && teamId.isEmpty()) {
            throw new InvalidCsvDataException(lineNumber, "An " + status + " incident must have an assigned team.");
        }
    }

    // Commas would break the CSV columns, so they are replaced with spaces when saving
    private static String removeCommas(String text) {
        return text.replace(",", " ");
    }
}