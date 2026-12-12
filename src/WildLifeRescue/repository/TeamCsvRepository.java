package WildLifeRescue.repository;

import WildLifeRescue.enums.AnimalType;
import WildLifeRescue.enums.TeamStatus;
import WildLifeRescue.exceptions.InvalidAnimalTypeException;
import WildLifeRescue.exceptions.InvalidCsvDataException;
import WildLifeRescue.exceptions.InvalidTeamException;
import WildLifeRescue.model.RescueTeam;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class TeamCsvRepository extends AbstractCsvRepository<RescueTeam> {

    private static final int COLUMN_COUNT = 8;

    public TeamCsvRepository(String path) {
        super(path);
    }

    @Override
    protected String getHeader() {
        return "teamId,members,animalCategories,skills,equipment,maxIncidents,status,workload";
    }

    @Override
    protected String getId(RescueTeam team) {
        return team.getTeamId();
    }

    // Converts one team into one CSV line, in the same column order as the header
    @Override
    protected String toCsvLine(RescueTeam team) {
        List<String> animalNames = new ArrayList<>();
        for (AnimalType type : team.getAnimalCategories()) {
            animalNames.add(type.name());
        }

        return team.getTeamId() + ","
                + joinMultiValue(team.getMembers()) + ","
                + joinMultiValue(animalNames) + ","
                + joinMultiValue(team.getSkills()) + ","
                + joinMultiValue(team.getEquipment()) + ","
                + team.getMaxSimultaneousIncidents() + ","
                + team.getStatus().name() + ","
                + team.getCurrentWorkload();
    }

    // Converts one CSV line into a RescueTeam; any problem becomes an InvalidCsvDataException with the line number
    @Override
    protected RescueTeam parseLine(String line, int lineNumber) throws InvalidCsvDataException {
        String[] columns = line.split(",", -1);
        if (columns.length != COLUMN_COUNT) {
            throw new InvalidCsvDataException(lineNumber,
                    "Expected " + COLUMN_COUNT + " columns but found " + columns.length + ".");
        }

        try {
            String teamId = columns[0].trim();
            List<String> members = splitMultiValue(columns[1]);

            Set<AnimalType> animalCategories = new HashSet<>();
            for (String animal : splitMultiValue(columns[2])) {
                animalCategories.add(AnimalType.fromString(animal));
            }

            Set<String> skills = new HashSet<>(splitMultiValue(columns[3]));
            Set<String> equipment = new HashSet<>(splitMultiValue(columns[4]));
            int maxIncidents = Integer.parseInt(columns[5].trim());
            TeamStatus status = TeamStatus.fromString(columns[6]);
            int workload = Integer.parseInt(columns[7].trim());

            return new RescueTeam(teamId, members, animalCategories, skills, equipment,
                    maxIncidents, status, workload);

        } catch (InvalidAnimalTypeException | InvalidTeamException | IllegalArgumentException e) {
            // IllegalArgumentException also covers NumberFormatException from Integer.parseInt
            throw new InvalidCsvDataException(lineNumber, e.getMessage());
        }
    }
}