# Valar benchmarks

JMH (Java Microbenchmark Harness) benchmarks for the validation paths in `valar-core`. The suite covers synchronous
and asynchronous validation of simple and nested case classes, on both the valid and the invalid path.

## Overview

- Synchronous validation of a simple case class and a nested case class.
- Asynchronous validation mixing synchronous and asynchronous rules.
- Valid and invalid inputs, to separate validation cost from error-construction cost.

## Benchmark results

Measured on 2026-12-01 on an AMD Ryzen 9 9950X3D (16 cores, 32 threads), Linux 7.3.5, Temurin JDK 25
(25+36-LTS). One fork, one thread, five warmup iterations and five measurement iterations of one second each.

| Benchmark            | Mode | Score    | Error    | Units |
|----------------------|------|----------|----------|-------|
| `syncSimpleValid`    | avgt | 18.934   | ± 0.203  | ns/op |
| `syncSimpleInvalid`  | avgt | 80.980   | ± 1.017  | ns/op |
| `syncNestedValid`    | avgt | 46.325   | ± 0.405  | ns/op |
| `syncNestedInvalid`  | avgt | 156.625  | ± 2.459  | ns/op |
| `asyncSimpleValid`   | avgt | 4725.089 | ± 219.884 | ns/op |
| `asyncSimpleInvalid` | avgt | 4556.469 | ± 753.983 | ns/op |
| `asyncNestedValid`   | avgt | 9069.665 | ± 763.734 | ns/op |
| `asyncNestedInvalid` | avgt | 9255.080 | ± 612.542 | ns/op |

JMH prints these numbers with the decimal separator of the system locale; the table uses dots.

Earlier tables in this file came from a different machine and a different JDK and have been replaced. Do not read the
difference between those figures and these as an improvement: the hardware changed, and so did the JDK. The numbers
are from one machine and one JVM; re-run the suite on the target platform before using them to size anything.

## Reading the numbers

Synchronous validation of a valid simple object takes about 19 ns. The invalid case costs about 81 ns, because it
constructs a `ValidationError`. The nested cases take 46 ns (valid) and 157 ns (invalid). The nested valid case is slower than the simple valid case
(19 ns) and still faster than the invalid simple case (81 ns), which suggests error construction costs more than
validating a second object.

Asynchronous validation takes 4.5-9.3 microseconds. The `Future` allocation, the `ExecutionContext` dispatch, and the
`Await.result` call in the benchmark account for most of that; the validation work is the synchronous path listed
above. The benchmark measures the blocking round trip, not a pipelined workload.

## Running benchmarks

All benchmarks:

```bash
sbt "valarBenchmarks / Jmh / run"
```

A subset, by regular expression:

```bash
# Only synchronous benchmarks
sbt "valarBenchmarks / Jmh / run .*sync.*"

# Only asynchronous benchmarks
sbt "valarBenchmarks / Jmh / run .*async.*"

# Only the valid-input benchmarks
sbt "valarBenchmarks / Jmh / run .*Valid.*"
```

Custom iteration counts and output format:

```bash
sbt "valarBenchmarks / Jmh / run -i 10 -wi 5 -f 2"
sbt "valarBenchmarks / Jmh / run -rf json"
```

List the available benchmarks:

```bash
sbt "valarBenchmarks / Jmh / run -l"
```

## Benchmark configuration

The harness uses five warmup iterations of one second, five measurement iterations of one second, one fork, one
thread, and average time mode (ns/op).

## Test data

```scala
case class SimpleUser(name: String, age: Int)
case class NestedCompany(name: String, owner: SimpleUser)
```

`name` must be non-empty and `age` must be non-negative.

## Understanding the output

- `ns/op`: nanoseconds per operation; lower is better.
- `Error`: the 99.9% confidence interval.
- `avgt`: average time across iterations.

## Profiling

JMH ships profilers that can be attached to a run:

```bash
# CPU profiling
sbt "valarBenchmarks / Jmh / run -prof comp"

# Allocation profiling
sbt "valarBenchmarks / Jmh / run -prof gc"

# Stack profiling
sbt "valarBenchmarks / Jmh / run -prof stack"
```

## Adding a benchmark

1. Add the method to `ValarBenchmark.scala`.
2. Annotate it with `@Benchmark`.
3. Return the benchmark result so dead-code elimination cannot remove the call.
4. Follow the existing naming: `sync` or `async`, then `Simple` or `Nested`, then `Valid` or `Invalid`.

## Dependencies

- JMH 1.37
- Scala 3.9.0
- JDK 25

## Notes

- Results vary with JVM version, hardware, and system load.
- Run each benchmark more than once before comparing configurations.
- Interpret the first iterations with JVM warm-up in mind.
