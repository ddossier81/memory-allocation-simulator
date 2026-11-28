package memsim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class MemoryTest {

    @Test
    void newMemoryIsOneBigHole() {
        Memory memory = new Memory(10);

        assertEquals(List.of(new Hole(0, 9)), memory.holes());
        assertEquals(10, memory.freeSpace());
        assertEquals(10, memory.largestHole());
        assertTrue(memory.allocations().isEmpty());
    }

    @Test
    void allocationsStartAtTheLowestAddress() {
        Memory memory = new Memory(10);
        Process process = new Process(1, 5);

        assertTrue(memory.allocate(process, Strategy.BEST_FIT));

        assertEquals(new Allocation(0, 4, process), memory.allocationOf(1).orElseThrow());
        assertEquals(List.of(new Hole(5, 9)), memory.holes());
    }

    @Test
    void freeingNeighbouringProcessesCoalescesTheirHoles() {
        Memory memory = new Memory(10);
        memory.allocate(new Process(1, 2), Strategy.FIRST_FIT);
        memory.allocate(new Process(2, 3), Strategy.FIRST_FIT);
        memory.allocate(new Process(3, 3), Strategy.FIRST_FIT);

        memory.free(2);
        assertEquals(List.of(new Hole(2, 4), new Hole(8, 9)), memory.holes());

        memory.free(3);
        assertEquals(List.of(new Hole(2, 9)), memory.holes());
    }

    @Test
    void freeingAnUnknownProcessChangesNothing() {
        Memory memory = new Memory(4);
        memory.allocate(new Process(1, 2), Strategy.FIRST_FIT);

        assertFalse(memory.free(99));
        assertTrue(memory.contains(1));
    }

    @Test
    void compactsOnlyWhenFragmentationBlocksTheRequest() {
        Memory memory = new Memory(10);
        memory.allocate(new Process(1, 3), Strategy.FIRST_FIT);
        memory.allocate(new Process(2, 2), Strategy.FIRST_FIT);
        memory.allocate(new Process(3, 3), Strategy.FIRST_FIT);
        memory.free(1); // holes: 0-2 and 8-9

        // Fits in an existing hole: nothing moves.
        assertTrue(memory.allocate(new Process(4, 2), Strategy.BEST_FIT));
        assertEquals(3, memory.allocationOf(2).orElseThrow().low());
        assertEquals(0, memory.compactions());

        memory.free(4);
        memory.allocate(new Process(5, 1), Strategy.FIRST_FIT); // holes: 1-2 and 8-9
        Process big = new Process(6, 4);

        assertTrue(memory.allocate(big, Strategy.FIRST_FIT));

        // Everything slid towards zero in its original order, the new process went on top.
        assertEquals(0, memory.allocationOf(5).orElseThrow().low());
        assertEquals(1, memory.allocationOf(2).orElseThrow().low());
        assertEquals(3, memory.allocationOf(3).orElseThrow().low());
        assertEquals(new Allocation(6, 9, big), memory.allocationOf(6).orElseThrow());
        assertEquals(0, memory.freeSpace());
        assertEquals(1, memory.compactions());
    }

    @Test
    void rejectsRequestsLargerThanTheFreeSpaceWithoutMovingAnything() {
        Memory memory = new Memory(10);
        memory.allocate(new Process(1, 4), Strategy.FIRST_FIT);
        memory.allocate(new Process(2, 4), Strategy.FIRST_FIT);
        memory.free(1);

        assertFalse(memory.allocate(new Process(3, 7), Strategy.FIRST_FIT));
        assertEquals(4, memory.allocationOf(2).orElseThrow().low());
    }

    @Test
    void allocatingTheSameProcessTwiceIsAnError() {
        Memory memory = new Memory(10);
        Process process = new Process(1, 2);
        memory.allocate(process, Strategy.FIRST_FIT);

        assertThrows(IllegalStateException.class, () -> memory.allocate(process, Strategy.FIRST_FIT));
    }

    @Test
    void reportsNeighboursAndFragmentation() {
        Memory memory = new Memory(10);
        memory.allocate(new Process(1, 2), Strategy.FIRST_FIT);
        memory.allocate(new Process(2, 3), Strategy.FIRST_FIT);
        memory.allocate(new Process(3, 3), Strategy.FIRST_FIT);

        assertEquals(List.of(1, 3), memory.neighboursOf(2));
        assertEquals(List.of(2), memory.neighboursOf(1));
        assertEquals(0.0, memory.externalFragmentation());

        memory.free(2); // holes of 3 and 2
        assertTrue(memory.neighboursOf(1).isEmpty());
        assertEquals(0.4, memory.externalFragmentation(), 1e-9);
    }

    @Test
    void rendersOneCellPerAddress() {
        Memory memory = new Memory(6);
        memory.allocate(new Process(1, 2), Strategy.FIRST_FIT);
        memory.allocate(new Process(2, 1), Strategy.FIRST_FIT);
        memory.allocate(new Process(3, 2), Strategy.FIRST_FIT);
        memory.free(2);

        assertEquals("[ 1  1  .  3  3  .]", memory.render());
    }

    @Test
    void rejectsInvalidSizes() {
        assertThrows(IllegalArgumentException.class, () -> new Memory(0));
        assertThrows(IllegalArgumentException.class, () -> new Process(1, 0));
        assertThrows(IllegalArgumentException.class, () -> new Hole(3, 2));
        assertThrows(IllegalArgumentException.class, () -> new Allocation(0, 5, new Process(1, 2)));
    }
}
