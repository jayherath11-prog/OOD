# Urban Wildlife Rescue Coordination System

CM2601 Object Oriented Development coursework
Name: Jayathini Herath
RGU ID: 2609828

A Java console application that helps a wildlife rescue organisation
record animal rescue reports, set their priority and assign a suitable
rescue team.

## Requirements
- Java 14 or newer (developed with JDK 26)
- IntelliJ IDEA (recommended)

## How to run

### In IntelliJ
1. Open the project folder.
2. Open `src/WildLifeRescue/Main.java`.
3. Right-click `Main` and choose **Run 'Main.main()'**.

### From the command line
Run these from the project folder:

    javac -d out -sourcepath src src/WildLifeRescue/Main.java
    java -cp out WildLifeRescue.Main

Always run the program from the project folder, so it can find the `data` folder.

## Using the program
Choose a role first:
- **Reporter** – report an injured, trapped or lost animal
- **Rescue Coordinator** – view incidents, assign and register teams,
  import reports from a file, generate a rescue report
- **Rescue Team** – view your incidents and update their status

## Folders
- `src/` – source code (model, service, repository, concurrency, ui, enums, exceptions)
- `test/` – JUnit 5 tests
- `data/` – CSV files (`teams.csv`, `incidents.csv`, `new_reports.csv`)
- `reports/` – saved rescue reports (created when a report is saved)

Some rows in `teams.csv` and `incidents.csv` are invalid on purpose,
to show that bad data is skipped with a warning.

## Running the tests
1. Right-click the `test` folder and choose **Mark Directory as → Test Sources Root**.
2. Add JUnit 5 to the project if IntelliJ asks.
3. Right-click the `test` folder and choose **Run 'All Tests'**.
