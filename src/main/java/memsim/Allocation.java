package memsim;

import java.util.Objects;

/**
 * A region of memory occupied by a process.
 *
 * @param low     lowest address used by the process
 * @param high    highest address used by the process (inclusive)
 * @param process the process stored in this region
 */
public record Allocation(int low, int high, Process process) implements Block {

    public Allocation {
        Block.requireValidRange(low, high);
        Objects.requireNonNull(process, "process");
        if (high - low + 1 != process.size()) {
            throw new IllegalArgumentException(
                    "Range " + low + "-" + high + " does not match the size of " + process);
        }
    }

    /** Creates the allocation that places {@code process} at address {@code low}. */
    public static Allocation at(int low, Process process) {
        return new Allocation(low, low + process.size() - 1, process);
    }
}
