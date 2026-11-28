package memsim;

/**
 * A process that wants a contiguous region of memory.
 *
 * @param id   unique identifier of the process
 * @param size number of memory units the process occupies
 */
public record Process(int id, int size) {

    public Process {
        if (size <= 0) {
            throw new IllegalArgumentException("Process size must be positive, got " + size);
        }
    }
}
