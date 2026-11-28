package memsim;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Placement strategies for contiguous memory allocation.
 *
 * <p>Every strategy picks one hole out of the free list. When several holes are
 * equally good, the one with the lowest address wins.
 */
public enum Strategy {

    /** Takes the first hole, in address order, that is large enough. */
    FIRST_FIT("First Fit") {
        @Override
        Optional<Hole> pick(Stream<Hole> candidates) {
            return candidates.findFirst();
        }
    },

    /** Takes the smallest hole that is large enough, leaving the least leftover space. */
    BEST_FIT("Best Fit") {
        @Override
        Optional<Hole> pick(Stream<Hole> candidates) {
            return candidates.min(Comparator.comparingInt(Hole::size));
        }
    },

    /** Takes the largest hole, leaving the largest possible leftover hole. */
    WORST_FIT("Worst Fit") {
        @Override
        Optional<Hole> pick(Stream<Hole> candidates) {
            // Stream.max returns the last of several equal maxima, so the comparator
            // prefers lower addresses explicitly to keep the tie-break rule.
            return candidates.max(Comparator.comparingInt(Hole::size)
                    .thenComparing(Comparator.comparingInt(Hole::low).reversed()));
        }
    };

    private final String label;

    Strategy(String label) {
        this.label = label;
    }

    /**
     * Chooses the hole in which a request of the given size should be placed.
     *
     * @param holes free list, ordered by address
     * @param size  requested number of memory units
     * @return the selected hole, or empty if no single hole is large enough
     */
    public Optional<Hole> selectHole(List<Hole> holes, int size) {
        return pick(holes.stream().filter(hole -> hole.size() >= size));
    }

    /** Picks among holes that are already known to be large enough, in address order. */
    abstract Optional<Hole> pick(Stream<Hole> candidates);

    @Override
    public String toString() {
        return label;
    }
}
