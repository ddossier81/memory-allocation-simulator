package memsim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class StrategyTest {

    // Sizes 2, 5, 3, 5 in address order.
    private static final List<Hole> HOLES = List.of(
            new Hole(0, 1), new Hole(4, 8), new Hole(10, 12), new Hole(20, 24));

    @Test
    void firstFitTakesTheFirstHoleThatIsLargeEnough() {
        assertEquals(Optional.of(new Hole(4, 8)), Strategy.FIRST_FIT.selectHole(HOLES, 3));
    }

    @Test
    void bestFitTakesTheTightestHole() {
        assertEquals(Optional.of(new Hole(10, 12)), Strategy.BEST_FIT.selectHole(HOLES, 3));
    }

    @Test
    void worstFitTakesTheLargestHole() {
        assertEquals(Optional.of(new Hole(4, 8)), Strategy.WORST_FIT.selectHole(HOLES, 1));
    }

    @ParameterizedTest
    @EnumSource(Strategy.class)
    void tiesGoToTheLowestAddress(Strategy strategy) {
        List<Hole> equalHoles = List.of(new Hole(0, 2), new Hole(5, 7), new Hole(10, 12));

        assertEquals(Optional.of(new Hole(0, 2)), strategy.selectHole(equalHoles, 3));
    }

    @ParameterizedTest
    @EnumSource(Strategy.class)
    void noHoleIsSelectedWhenNoneIsLargeEnough(Strategy strategy) {
        assertTrue(strategy.selectHole(HOLES, 6).isEmpty());
    }
}
