package memsim;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Command line front end: replays a scenario with one or all placement strategies
 * and prints the memory layout after every event.
 */
public final class Main {

    /** Same scenario as examples/fragmentation.txt. */
    private static final List<String> DEMO = List.of(
            "memory 16",
            "alloc 1 2", "alloc 2 3", "alloc 3 2", "alloc 4 2", "alloc 5 2",
            "free 2", "free 4",
            "alloc 6 2", "alloc 7 5", "alloc 8 3", "alloc 9 1");

    private Main() {
    }

    public static void main(String[] args) {
        try {
            run(args);
        } catch (IllegalArgumentException | IOException e) {
            System.err.println("Error: " + e.getMessage());
            System.err.println();
            System.err.println(usage());
            System.exit(1);
        }
    }

    private static void run(String[] args) throws IOException {
        List<Strategy> strategies = List.of(Strategy.values());
        Scenario scenario = null;

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "-h", "--help" -> {
                    System.out.println(usage());
                    return;
                }
                case "-s", "--strategy" -> {
                    if (++i == args.length) {
                        throw new IllegalArgumentException("--strategy needs a value");
                    }
                    strategies = List.of(parseStrategy(args[i]));
                }
                default -> scenario = Scenario.load(Path.of(args[i]));
            }
        }

        if (scenario == null) {
            scenario = Scenario.parse(DEMO);
        }
        for (Strategy strategy : strategies) {
            replay(scenario, strategy);
        }
    }

    private static void replay(Scenario scenario, Strategy strategy) {
        Simulation simulation = new Simulation(
                scenario.events(), new Memory(scenario.memorySize()), strategy);
        Memory memory = simulation.memory();

        System.out.println("=== " + strategy + " ===");
        System.out.printf("%-18s %s%n", "start", memory.render());

        while (!simulation.isFinished()) {
            int rejectedBefore = simulation.rejected().size();
            int compactionsBefore = memory.compactions();
            Event event = simulation.step().orElseThrow();

            String note = "";
            if (simulation.rejected().size() > rejectedBefore) {
                note = "  <- rejected";
            } else if (memory.compactions() > compactionsBefore) {
                note = "  <- compacted first";
            }
            System.out.printf("%-18s %s%s%n", event, memory.render(), note);
        }

        System.out.printf("free: %d, largest hole: %d, external fragmentation: %.0f%%, compactions: %d, rejected: %s%n%n",
                memory.freeSpace(),
                memory.largestHole(),
                memory.externalFragmentation() * 100,
                memory.compactions(),
                simulation.rejected().isEmpty()
                        ? "none"
                        : simulation.rejected().stream()
                                .map(process -> "P" + process.id())
                                .collect(Collectors.joining(", ")));
    }

    private static Strategy parseStrategy(String name) {
        String normalized = name.toUpperCase(Locale.ROOT).replace('-', '_');
        return Arrays.stream(Strategy.values())
                .filter(strategy -> strategy.name().equals(normalized)
                        || strategy.name().equals(normalized + "_FIT"))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown strategy '" + name + "'"));
    }

    private static String usage() {
        return """
                Usage: memsim [--strategy first|best|worst] [scenario-file]

                Replays the allocate/free events of a scenario and prints the memory after
                each one. Without --strategy all three strategies are shown; without a
                scenario file a built-in demo is used.

                Scenario file format (one instruction per line, '#' starts a comment):
                  memory <size>
                  alloc <process-id> <size>
                  free <process-id>""";
    }
}
