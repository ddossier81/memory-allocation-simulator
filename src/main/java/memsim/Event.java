package memsim;

import java.util.Objects;

/**
 * One step of a simulation: a process asking for memory or giving it back.
 *
 * @param type    what happens
 * @param process the process it happens to
 */
public record Event(Type type, Process process) {

    /** Kind of memory request. */
    public enum Type { ALLOCATE, FREE }

    public Event {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(process, "process");
    }

    public static Event allocate(Process process) {
        return new Event(Type.ALLOCATE, process);
    }

    public static Event free(Process process) {
        return new Event(Type.FREE, process);
    }

    @Override
    public String toString() {
        return switch (type) {
            case ALLOCATE -> "allocate P" + process.id() + " (" + process.size() + ")";
            case FREE -> "free P" + process.id();
        };
    }
}
