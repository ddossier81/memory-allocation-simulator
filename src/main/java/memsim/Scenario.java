package memsim;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A memory size together with the events to replay on it.
 *
 * <p>Scenarios can be read from a small text format, one instruction per line:
 * <pre>
 * # comment
 * memory 10      total memory size
 * alloc 1 4      process 1 requests 4 units
 * free 1         process 1 releases its memory
 * </pre>
 *
 * @param memorySize total number of memory units
 * @param events     events in execution order
 */
public record Scenario(int memorySize, List<Event> events) {

    public Scenario {
        events = List.copyOf(events);
    }

    /** Reads a scenario file. */
    public static Scenario load(Path file) throws IOException {
        return parse(Files.readAllLines(file));
    }

    /**
     * Parses scenario lines.
     *
     * @throws IllegalArgumentException if a line is malformed, with its line number
     */
    public static Scenario parse(List<String> lines) {
        int memorySize = -1;
        Map<Integer, Process> processes = new HashMap<>();
        List<Event> events = new ArrayList<>();

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).replaceFirst("#.*", "").strip();
            if (line.isEmpty()) {
                continue;
            }
            String[] parts = line.split("\\s+");
            try {
                switch (parts[0].toLowerCase()) {
                    case "memory" -> memorySize = number(parts, 1);
                    case "alloc" -> {
                        Process process = new Process(number(parts, 1), number(parts, 2));
                        processes.put(process.id(), process);
                        events.add(Event.allocate(process));
                    }
                    case "free" -> {
                        Process process = processes.get(number(parts, 1));
                        if (process == null) {
                            throw new IllegalArgumentException("unknown process " + parts[1]);
                        }
                        events.add(Event.free(process));
                    }
                    default -> throw new IllegalArgumentException("unknown instruction '" + parts[0] + "'");
                }
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Line " + (i + 1) + ": " + e.getMessage(), e);
            }
        }

        if (memorySize <= 0) {
            throw new IllegalArgumentException("The scenario must declare a positive 'memory <size>'");
        }
        return new Scenario(memorySize, events);
    }

    private static int number(String[] parts, int index) {
        if (index >= parts.length) {
            throw new IllegalArgumentException("missing argument for '" + parts[0] + "'");
        }
        try {
            return Integer.parseInt(parts[index]);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("'" + parts[index] + "' is not a number");
        }
    }
}
