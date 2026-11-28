package memsim;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A fixed-size memory managed with contiguous allocation.
 *
 * <p>Only the allocations are stored, sorted by address. The free list is derived
 * from the gaps between them, which means neighbouring holes are always
 * coalesced and never need to be merged explicitly.
 */
public final class Memory {

    private final int size;
    private final List<Allocation> allocations = new ArrayList<>();
    private int compactions;

    /**
     * Creates an empty memory with addresses {@code 0 .. size - 1}.
     *
     * @param size total number of memory units
     */
    public Memory(int size) {
        if (size <= 0) {
            throw new IllegalArgumentException("Memory size must be positive, got " + size);
        }
        this.size = size;
    }

    /**
     * Tries to place a process using the given strategy. If no single hole is large
     * enough but the total free space is, the memory is compacted first.
     *
     * @return {@code true} if the process is in memory afterwards, {@code false} if
     *         there is not enough free space for it
     */
    public boolean allocate(Process process, Strategy strategy) {
        if (contains(process.id())) {
            throw new IllegalStateException("Process " + process.id() + " is already allocated");
        }
        if (freeSpace() < process.size()) {
            return false;
        }

        Optional<Hole> hole = strategy.selectHole(holes(), process.size());
        if (hole.isEmpty()) {
            // Enough space overall, but too fragmented: squeeze the holes together.
            compact();
            hole = strategy.selectHole(holes(), process.size());
        }

        insertSorted(Allocation.at(hole.orElseThrow().low(), process));
        return true;
    }

    /**
     * Releases the memory held by a process.
     *
     * @return {@code true} if the process was allocated
     */
    public boolean free(int processId) {
        return allocations.removeIf(allocation -> allocation.process().id() == processId);
    }

    /**
     * Moves every allocation towards address zero, keeping their order, so that all
     * free space ends up in a single hole at the top of the memory.
     */
    public void compact() {
        compactions++;
        int nextLow = 0;
        for (int i = 0; i < allocations.size(); i++) {
            Allocation moved = Allocation.at(nextLow, allocations.get(i).process());
            allocations.set(i, moved);
            nextLow = moved.high() + 1;
        }
    }

    /** How many times the memory has been compacted so far. */
    public int compactions() {
        return compactions;
    }

    /** Total number of memory units. */
    public int size() {
        return size;
    }

    public boolean contains(int processId) {
        return allocationOf(processId).isPresent();
    }

    /** The region occupied by a process, if it is currently allocated. */
    public Optional<Allocation> allocationOf(int processId) {
        return allocations.stream()
                .filter(allocation -> allocation.process().id() == processId)
                .findFirst();
    }

    /** Allocated regions, ordered by address. */
    public List<Allocation> allocations() {
        return List.copyOf(allocations);
    }

    /** Free regions, ordered by address. Adjacent free space is reported as one hole. */
    public List<Hole> holes() {
        List<Hole> holes = new ArrayList<>();
        int nextFree = 0;
        for (Allocation allocation : allocations) {
            if (nextFree < allocation.low()) {
                holes.add(new Hole(nextFree, allocation.low() - 1));
            }
            nextFree = allocation.high() + 1;
        }
        if (nextFree < size) {
            holes.add(new Hole(nextFree, size - 1));
        }
        return holes;
    }

    /** All regions of the memory, free and allocated, ordered by address. */
    public List<Block> blocks() {
        List<Block> blocks = new ArrayList<>(allocations);
        blocks.addAll(holes());
        blocks.sort((a, b) -> Integer.compare(a.low(), b.low()));
        return blocks;
    }

    /** Sum of all hole sizes. */
    public int freeSpace() {
        return size - allocations.stream().mapToInt(Allocation::size).sum();
    }

    /** Size of the largest hole, or zero if the memory is full. */
    public int largestHole() {
        return holes().stream().mapToInt(Hole::size).max().orElse(0);
    }

    /**
     * Share of the free space that is unusable for a request the size of all free
     * space: 0 when the free space is one hole, approaching 1 as it is scattered.
     */
    public double externalFragmentation() {
        int free = freeSpace();
        return free == 0 ? 0 : 1.0 - (double) largestHole() / free;
    }

    /** Ids of the processes stored directly below and above the given process. */
    public List<Integer> neighboursOf(int processId) {
        List<Integer> neighbours = new ArrayList<>();
        allocationOf(processId).ifPresent(own -> {
            for (Allocation other : allocations) {
                if (other.high() + 1 == own.low() || own.high() + 1 == other.low()) {
                    neighbours.add(other.process().id());
                }
            }
        });
        return neighbours;
    }

    /**
     * Draws the memory as one line with a cell per address, for example
     * {@code [ 1  1  .  .  .  3  3  3  4  4]}, where dots are free cells.
     */
    public String render() {
        int width = Math.max(2, String.valueOf(
                allocations.stream().mapToInt(a -> a.process().id()).max().orElse(0)).length() + 1);
        StringBuilder line = new StringBuilder("[");
        for (Block block : blocks()) {
            String cell = switch (block) {
                case Allocation allocation -> String.valueOf(allocation.process().id());
                case Hole hole -> ".";
            };
            line.append((" ".repeat(width - cell.length()) + cell + " ").repeat(block.size()));
        }
        line.setLength(line.length() - 1);
        return line.append("]").toString();
    }

    @Override
    public String toString() {
        StringBuilder text = new StringBuilder("Memory (" + size + " units)\n");
        for (Block block : blocks()) {
            String content = switch (block) {
                case Allocation allocation -> "process " + allocation.process().id();
                case Hole hole -> "free";
            };
            text.append(String.format("  %4d - %-4d %s%n", block.low(), block.high(), content));
        }
        return text.toString();
    }

    private void insertSorted(Allocation allocation) {
        int index = 0;
        while (index < allocations.size() && allocations.get(index).low() < allocation.low()) {
            index++;
        }
        allocations.add(index, allocation);
    }
}
