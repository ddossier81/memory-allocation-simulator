package memsim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class SimulationTest {

    private final Process p1 = new Process(1, 2);
    private final Process p2 = new Process(2, 3);
    private final Process p3 = new Process(3, 3);
    private final Process p4 = new Process(4, 2);

    /** Fills 8 of 10 units, frees the middle process, then places a 2-unit process. */
    private Simulation simulation(Strategy strategy) {
        return new Simulation(
                List.of(
                        Event.allocate(p1),
                        Event.allocate(p2),
                        Event.allocate(p3),
                        Event.free(p2),
                        Event.allocate(p4),
                        Event.free(p3)),
                new Memory(10),
                strategy);
    }

    @Test
    void runsEventsInOrderAndStopsWhenAsked() {
        Simulation simulation = simulation(Strategy.FIRST_FIT);

        simulation.run(3);

        assertFalse(simulation.isFinished());
        assertEquals(3, simulation.pendingEvents().size());
        assertEquals(List.of(p1, p2, p3),
                simulation.memory().allocations().stream().map(Allocation::process).toList());
        assertEquals(List.of(new Hole(8, 9)), simulation.memory().holes());
    }

    @Test
    void firstFitReusesTheLowestHole() {
        Simulation simulation = simulation(Strategy.FIRST_FIT);

        simulation.run(5);

        // [1 1 4 4 . 3 3 3 . .]
        assertEquals(new Allocation(2, 3, p4), simulation.memory().allocationOf(4).orElseThrow());
        assertEquals(List.of(new Hole(4, 4), new Hole(8, 9)), simulation.memory().holes());
    }

    @Test
    void bestFitReusesTheTightestHole() {
        Simulation simulation = simulation(Strategy.BEST_FIT);

        simulation.run(5);

        // [1 1 . . . 3 3 3 4 4]
        assertEquals(new Allocation(8, 9, p4), simulation.memory().allocationOf(4).orElseThrow());
        assertEquals(List.of(new Hole(2, 4)), simulation.memory().holes());
    }

    @Test
    void worstFitUsesTheLargestHole() {
        Simulation simulation = simulation(Strategy.WORST_FIT);

        simulation.run(5);

        // [1 1 4 4 . 3 3 3 . .]
        assertEquals(new Allocation(2, 3, p4), simulation.memory().allocationOf(4).orElseThrow());
    }

    @Test
    void runAllFinishesTheSimulation() {
        Simulation simulation = simulation(Strategy.BEST_FIT);

        simulation.runAll();

        assertTrue(simulation.isFinished());
        assertTrue(simulation.step().isEmpty());
        assertTrue(simulation.rejected().isEmpty());
        assertEquals(6, simulation.memory().largestHole());
    }

    @Test
    void processesThatDoNotFitAreRecordedAsRejected() {
        Process huge = new Process(9, 11);
        Simulation simulation = new Simulation(
                List.of(Event.allocate(p1), Event.allocate(huge), Event.allocate(p2)),
                new Memory(10),
                Strategy.FIRST_FIT);

        simulation.runAll();

        assertEquals(List.of(huge), simulation.rejected());
        assertTrue(simulation.memory().contains(1));
        assertTrue(simulation.memory().contains(2));
    }

    @Test
    void parsesScenarioFiles() {
        Scenario scenario = Scenario.parse(List.of(
                "# demo",
                "memory 8",
                "",
                "alloc 1 4   # first process",
                "FREE 1"));

        Process process = new Process(1, 4);
        assertEquals(8, scenario.memorySize());
        assertEquals(List.of(Event.allocate(process), Event.free(process)), scenario.events());
    }

    @Test
    void reportsTheLineOfAScenarioError() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> Scenario.parse(List.of("memory 8", "alloc 1 four")));

        assertTrue(error.getMessage().startsWith("Line 2"), error.getMessage());
        assertThrows(IllegalArgumentException.class, () -> Scenario.parse(List.of("alloc 1 2")));
        assertThrows(IllegalArgumentException.class, () -> Scenario.parse(List.of("memory 8", "free 3")));
    }
}
