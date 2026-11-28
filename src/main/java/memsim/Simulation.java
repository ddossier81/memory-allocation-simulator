package memsim;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;

/**
 * Replays a sequence of allocate/free events against a {@link Memory} using one
 * placement {@link Strategy}, and records which processes could not be placed.
 */
public final class Simulation {

    private final Queue<Event> pending;
    private final Memory memory;
    private final Strategy strategy;
    private final List<Process> rejected = new ArrayList<>();

    public Simulation(Collection<Event> events, Memory memory, Strategy strategy) {
        this.pending = new ArrayDeque<>(events);
        this.memory = Objects.requireNonNull(memory, "memory");
        this.strategy = Objects.requireNonNull(strategy, "strategy");
    }

    /**
     * Executes the next event.
     *
     * @return the event that was executed, or empty if the simulation is finished
     */
    public Optional<Event> step() {
        Event event = pending.poll();
        if (event == null) {
            return Optional.empty();
        }

        switch (event.type()) {
            case ALLOCATE -> {
                if (!memory.allocate(event.process(), strategy)) {
                    rejected.add(event.process());
                }
            }
            case FREE -> memory.free(event.process().id());
        }
        return Optional.of(event);
    }

    /** Executes up to {@code count} events, stopping early if none are left. */
    public void run(int count) {
        for (int i = 0; i < count && !isFinished(); i++) {
            step();
        }
    }

    /** Executes every remaining event. */
    public void runAll() {
        while (!isFinished()) {
            step();
        }
    }

    public boolean isFinished() {
        return pending.isEmpty();
    }

    /** Events that have not been executed yet, in execution order. */
    public List<Event> pendingEvents() {
        return List.copyOf(pending);
    }

    /** Processes whose allocation failed because the memory was too full. */
    public List<Process> rejected() {
        return List.copyOf(rejected);
    }

    public Memory memory() {
        return memory;
    }

    public Strategy strategy() {
        return strategy;
    }
}
