package memsim;

/**
 * A free region of memory.
 *
 * @param low  lowest free address
 * @param high highest free address (inclusive)
 */
public record Hole(int low, int high) implements Block {

    public Hole {
        Block.requireValidRange(low, high);
    }
}
