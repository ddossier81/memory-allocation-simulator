# Memory Allocation Simulator

> Replays allocate/free requests against a fixed-size memory and shows how First Fit, Best Fit and
> Worst Fit place processes, fragment the free space and fall back to compaction.

A small, dependency-free Java library with a command line front end. It models contiguous memory
allocation the way an operating system without paging would do it: every process needs one
unbroken range of addresses, freed ranges turn into holes, and neighbouring holes merge.

```text
=== First Fit ===
free P4            [ 1  1  .  .  .  3  3  .  .  5  5  .  .  .  .  .]
allocate P6 (2)    [ 1  1  6  6  .  3  3  .  .  5  5  .  .  .  .  .]
allocate P7 (5)    [ 1  1  6  6  .  3  3  .  .  5  5  7  7  7  7  7]
allocate P8 (3)    [ 1  1  6  6  3  3  5  5  7  7  7  7  7  8  8  8]   <- compacted first

=== Best Fit ===
free P4            [ 1  1  .  .  .  3  3  .  .  5  5  .  .  .  .  .]
allocate P6 (2)    [ 1  1  .  .  .  3  3  6  6  5  5  .  .  .  .  .]
allocate P7 (5)    [ 1  1  .  .  .  3  3  6  6  5  5  7  7  7  7  7]
allocate P8 (3)    [ 1  1  8  8  8  3  3  6  6  5  5  7  7  7  7  7]

=== Worst Fit ===
free P4            [ 1  1  .  .  .  3  3  .  .  5  5  .  .  .  .  .]
allocate P6 (2)    [ 1  1  .  .  .  3  3  .  .  5  5  6  6  .  .  .]
allocate P7 (5)    [ 1  1  3  3  5  5  6  6  7  7  7  7  7  .  .  .]   <- compacted first
allocate P8 (3)    [ 1  1  3  3  5  5  6  6  7  7  7  7  7  8  8  8]
```

## Features

- **Three placement strategies** – First Fit, Best Fit and Worst Fit, with a deterministic
  tie-break (lowest address wins).
- **Automatic coalescing** – only allocations are stored; holes are derived from the gaps between
  them, so adjacent free ranges can never exist as separate holes.
- **Compaction on demand** – when the free space would be enough but is too scattered, processes
  slide towards address 0 (keeping their order) and the request is retried.
- **Rejection tracking** – requests that exceed the total free space are recorded, not dropped.
- **Metrics** – free space, largest hole, external fragmentation and number of compactions per run.
- **Scenario files** – a three-keyword text format to describe your own workloads.

## Tech stack

Java 21 (records, sealed interfaces, pattern matching for `switch`) · Gradle · JUnit 5

## Getting started

Requires JDK 21 or newer. Gradle is downloaded by the included wrapper.

```bash
# Run the built-in demo with all three strategies
./gradlew run

# Run your own scenario with a single strategy
./gradlew run --args="--strategy best examples/fragmentation.txt"

# Run the test suite
./gradlew test
```

On Windows use `gradlew.bat` instead of `./gradlew`.

### Scenario format

```text
# comment
memory 16     # total memory size, addresses 0..15
alloc 1 4     # process 1 requests 4 units
free 1        # process 1 releases its memory
```

## Using it as a library

```java
Process editor = new Process(1, 4);
Process browser = new Process(2, 6);

Simulation simulation = new Simulation(
        List.of(Event.allocate(editor), Event.allocate(browser), Event.free(editor)),
        new Memory(16),
        Strategy.BEST_FIT);

simulation.runAll();

simulation.memory().holes();        // [Hole[low=0, high=3], Hole[low=10, high=15]]
simulation.memory().largestHole();  // 6
simulation.rejected();              // []
```

## Project structure

```text
src/main/java/memsim/
├── Block.java        # sealed interface for a memory region: Hole | Allocation
├── Hole.java         # free region
├── Allocation.java   # region occupied by a process
├── Process.java      # id + size
├── Strategy.java     # First/Best/Worst Fit hole selection
├── Memory.java       # allocate, free, compact, metrics, rendering
├── Event.java        # allocate/free request
├── Simulation.java   # replays events and tracks rejected processes
├── Scenario.java     # scenario file parser
└── Main.java         # command line interface
src/test/java/memsim/ # unit tests for memory, strategies and simulation
examples/             # sample scenario
```

## Design notes

- `Memory` keeps a single sorted list of allocations as its source of truth. Deriving the free
  list on demand costs O(n) per query, which is irrelevant at simulation scale and removes a whole
  class of bookkeeping bugs (stale or unmerged holes).
- Strategies are enum constants that only decide *which hole* to use, so adding another policy
  (for example Next Fit) is one more constant and no changes to `Memory`.
- Compaction is deliberately the last resort: it only runs when a request fits in the total free
  space but in no single hole, mirroring how expensive it is on a real system.
