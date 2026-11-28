package memsim;

/**
 * A contiguous region of memory, described by its inclusive address range.
 * A block is either a {@link Hole} (free) or an {@link Allocation} (in use).
 */
public sealed interface Block permits Hole, Allocation {

    /** Lowest address of the block. */
    int low();

    /** Highest address of the block (inclusive). */
    int high();

    /** Number of memory units covered by the block. */
    default int size() {
        return high() - low() + 1;
    }

    /** Throws if the range is empty or starts below address zero. */
    static void requireValidRange(int low, int high) {
        if (low < 0 || low > high) {
            throw new IllegalArgumentException("Invalid address range " + low + "-" + high);
        }
    }
}
