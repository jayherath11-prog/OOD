package WildLifeRescue.repository;

import WildLifeRescue.exceptions.DataFileException;
import WildLifeRescue.exceptions.InvalidCsvDataException;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public abstract class AbstractCsvRepository<T> {
    private final Path file;
    private final List<String> warningMessages = new ArrayList<>();

    protected AbstractCsvRepository(String path){
        file = Path.of(path);
    }

    // A helper method to split one column's value into its parts
    protected static List<String> splitMultiValue(String value){
        List<String> resultList = new ArrayList<>();
        if(value == null || value.isBlank()){
            return resultList;
        }
        String[] itemList = value.split(";");
        for(String word:itemList){
            String trimmedWord = word.trim();
            if(!(trimmedWord.isBlank())){
                resultList.add(trimmedWord);
            }
        }
        return resultList;
    }

    protected static String joinMultiValue(Collection<String> itemList){
        return String.join(";",itemList);
    }

    // The 4 abstract methods
    protected abstract String getHeader();

    protected abstract T parseLine(String line, int lineNumber) throws InvalidCsvDataException;

    protected abstract String toCsvLine(T object);

    protected abstract String getId(T object);

    // Messages about rows skipped during the last load
    public List<String> getWarnings() {
        return Collections.unmodifiableList(warningMessages);
    }

    // Reads the file line by line and returns all valid objects; bad rows are skipped and recorded as warnings
    public synchronized List<T> loadFile() throws DataFileException {
        warningMessages.clear();
        List<T> items = new ArrayList<>();
        Set<String> idsSeen = new HashSet<>();

        if (!Files.exists(file)) {
            return items;
        }

        try (BufferedReader reader = Files.newBufferedReader(file)) {
            reader.readLine();              // skip the header row
            int lineNumber = 1;
            String line;

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) {
                    continue;
                }
                try {
                    T item = parseLine(line, lineNumber);
                    String id = getId(item);
                    if (!idsSeen.add(id)) {
                        warningMessages.add("Line " + lineNumber + ": duplicate ID " + id + ", row skipped.");
                    } else {
                        items.add(item);
                    }
                } catch (InvalidCsvDataException e) {
                    warningMessages.add(e.getMessage() + " Row skipped.");
                }
            }
        } catch (IOException e) {
            throw new DataFileException("Could not read file: " + file, e);
        }
        return items;
    }

    // Writes the header and all objects to the file, replacing its contents
    public synchronized void saveAll(List<T> items) throws DataFileException {
        try {
            Path folder = file.getParent();
            if (folder != null) {
                Files.createDirectories(folder);
            }
            try (BufferedWriter writer = Files.newBufferedWriter(file)) {
                writer.write(getHeader());
                writer.write("--------------------------------------------------------------------");
                for (T item : items) {
                    writer.write(toCsvLine(item));
                    writer.newLine();
                }
            }
        } catch (IOException e) {
            throw new DataFileException("Could not save file: " + file, e);
        }
    }
}