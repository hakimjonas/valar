# Valar - type-safe validation for Scala 3

> **Archived.** Development moved to
> [`ardaproject/arda-scala`](https://github.com/ardaproject/arda-scala).
> Published artifacts are now under `org.ardaproject` at version `1.1.0-alpha.2`
> (`valar-core_3`, `valar-munit_3`, `valar-translator_3`); the old `net.ghoula` releases
> remain on Maven Central as historical versions.

[![Maven Central](https://img.shields.io/maven-central/v/net.ghoula/valar-core_3?label=maven-central&style=flat-square)](https://central.sonatype.com/artifact/net.ghoula/valar-core_3)
[![Scala CI and GitHub Release](https://github.com/hakimjonas/valar/actions/workflows/scala.yml/badge.svg)](https://github.com/hakimjonas/valar/actions/workflows/scala.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg?style=flat-square)](https://opensource.org/licenses/MIT)

Valar is a validation library for Scala 3. Validators are derived from types with inline metaprogramming, and a
failed validation returns a `ValidationResult.Invalid` that carries a `ValidationError` per failure, with a field path,
the expected and actual values, and optional codes and severity.

## What's new in 0.7.0

* `Validator.derive` and `AsyncValidator.derive` accept enums and sealed hierarchies. Parameterless enums validate as
  pass-through. Product cases dispatch on the runtime ordinal to the case's own validator, which is derived from field
  validators when none is in scope.
* Scala Native artifacts are discontinued. 0.7.0 publishes JVM artifacts only; 0.6.0 is the last release with
  `native0.5` artifacts.
* Artifacts are built with Scala 3.9.0, on sbt 2.1.2 and JDK 25.

See [MIGRATION.md](MIGRATION.md) for upgrade instructions.

## Features

* `ValidationResult[A]` separates valid values from accumulated errors in the type.
* `Validator.derive` derives instances for case classes, enums, and sealed hierarchies.
* Error accumulation is the default; `flatMap` and `zipFailFast` stop at the first failure.
* `ValidationError` records the field path, the expected and actual values, and optional codes and severity.
* Named tuples (Scala 3.7 and later) produce field-aware error messages.
* Built-in validators for common types are pass-through, so derivation works without configuration and constraints
  stay opt-in.

## Available artifacts

Valar publishes JVM artifacts for Scala 3:

| Module         | Artifact ID        | Maven Central                                                                                                                                                                                                    |
|----------------|--------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| **Core**       | valar-core_3       | [![Maven Central](https://img.shields.io/maven-central/v/net.ghoula/valar-core_3?label=latest&style=flat-square)](https://central.sonatype.com/artifact/net.ghoula/valar-core_3)                                 |
| **MUnit**      | valar-munit_3      | [![Maven Central](https://img.shields.io/maven-central/v/net.ghoula/valar-munit_3?label=latest&style=flat-square)](https://central.sonatype.com/artifact/net.ghoula/valar-munit_3)                               |
| **Translator** | valar-translator_3 | [![Maven Central](https://img.shields.io/maven-central/v/net.ghoula/valar-translator_3?label=latest&style=flat-square)](https://central.sonatype.com/artifact/net.ghoula/valar-translator_3)                     |

## Performance

### Complexity

| Operation                       | Time                | Space   | Notes                                       |
|---------------------------------|---------------------|---------|---------------------------------------------|
| Case class derivation           | compile time        | none    | Generated code, no runtime reflection       |
| Single field validation         | O(1)                | O(1)    |                                             |
| Collection validation           | O(n)                | O(n)    | n = collection size, with optional limits   |
| Nested case classes             | O(total fields)     | O(errors) | Errors accumulate across the field tree   |
| Union type validation           | O(types)            | O(errors) | Each member is tried in turn              |

### Benchmark results

[JMH benchmarks](https://github.com/hakimjonas/valar/blob/main/valar-benchmarks/README.md) cover synchronous and
asynchronous validation of simple and nested case classes. On an AMD Ryzen 9 9950X3D with Temurin JDK 25, synchronous
validation of a valid simple object takes about 19 ns, an invalid one about 81 ns, and nested cases 46 ns and 157 ns.
Asynchronous validation takes 4.5-9.3 microseconds, where the `Future` and `ExecutionContext` overhead dominates.
Absolute numbers depend on the machine and JVM; run the benchmarks on the target platform before drawing conclusions.

## Additional resources

- [Performance benchmarks](https://github.com/hakimjonas/valar/blob/main/valar-benchmarks/README.md)
- [Testing guide](https://github.com/hakimjonas/valar/blob/main/valar-munit/README.md)
- [Internationalization](https://github.com/hakimjonas/valar/blob/main/valar-translator/README.md)
- [Troubleshooting guide](https://github.com/hakimjonas/valar/blob/main/TROUBLESHOOTING.md)

## Installation

Add the following to your build.sbt:

```scala
// The core validation library
libraryDependencies += "net.ghoula" %% "valar-core" % "0.7.0"

// Optional: For internationalization (i18n) support
libraryDependencies += "net.ghoula" %% "valar-translator" % "0.7.0"

// Optional: For enhanced testing with MUnit
libraryDependencies += "net.ghoula" %% "valar-munit" % "0.7.0" % Test
```

## Basic usage

Built-in validators are pass-through by default, so the constraints are the ones you define.

```scala
import net.ghoula.valar.*
import net.ghoula.valar.ValidationResult.{Invalid, Valid}
import net.ghoula.valar.ValidationHelpers.*

case class User(name: String, age: Option[Int])

// Define a custom validator for String
given Validator[String] with {
  def validate(value: String): ValidationResult[String] =
    nonEmpty(value, _ => "Name must not be empty")
}

// Define a custom validator for Int
given Validator[Int] with {
  def validate(value: Int): ValidationResult[Int] =
    nonNegativeInt(value, i => s"Age must be non-negative, got $i")
}

// Automatically derive a Validator for the case class User using the givens above
given Validator[User] = Validator.derive

val user = User("", Some(-10))
val result: ValidationResult[User] = Validator[User].validate(user)

result match {
  case Valid(validUser) => println(s"Valid user: $validUser")
  case Invalid(errors) =>
    println("Validation Failed:")
    println(errors.map(_.prettyPrint(indent = 2)).mkString("\n"))
}
```

## Enums and sealed hierarchies

`Validator.derive` and `AsyncValidator.derive` accept any type with a `Mirror.Of`, so sum types need no hand-written
`match`:

```scala
import net.ghoula.valar.*

sealed trait Payment
case class Card(number: String) extends Payment
case class Cash(amount: Int) extends Payment

given Validator[Payment] = Validator.derive

// Parameterless enums are pass-through
enum Status { case Active, Suspended }
given Validator[Status] = Validator.derive

val checked = Validator[Payment].validate(Cash(100))
```

Each product case uses the `Validator` in scope for its type; otherwise `derive` builds one from the field validators,
exactly as it does for a standalone case class. A missing field validator fails at compile time.

## Testing with valar-munit

The optional valar-munit module provides `ValarSuite`, a `FunSuite` with assertions for `ValidationResult`.

```scala
import net.ghoula.valar.*
import net.ghoula.valar.munit.ValarSuite

class UserValidationSuite extends ValarSuite {
  // A given Validator for User must be in scope
  given Validator[User] = Validator.derive

  test("a valid user should pass validation") {
    val result = Validator[User].validate(User("John", Some(25)))
    val validUser = assertValid(result) // Fails test if Invalid, returns User if Valid
    assertEquals(validUser.name, "John")
  }

  test("a single validation error should be reported correctly") {
    val result = Validator[User].validate(User("", Some(25)))
    // Use assertHasOneError for the common case of a single error
    assertHasOneError(result) { error =>
      assertEquals(error.fieldPath, List("name"))
      assert(error.message.contains("empty"))
    }
  }

  test("multiple validation errors should be accumulated") {
    val result = Validator[User].validate(User("", Some(-10)))
    // Use assertInvalid for testing error accumulation
    assertInvalid(result) { errors =>
      assertEquals(errors.size, 2)
      assert(errors.exists(_.fieldPath.contains("name")))
      assert(errors.exists(_.fieldPath.contains("age")))
    }
  }
}
```

## Core components

### ValidationResult

`ValidationResult[+A]` is an enum:

```scala
import net.ghoula.valar.ValidationErrors.ValidationError

enum ValidationResult[+A] {
  case Valid(value: A)
  case Invalid(errors: Vector[ValidationError])
}
```

`ValidationResult.invalid` requires at least one error and throws `IllegalArgumentException` on an empty vector.
`ValidationResult.fromEitherErrors` substitutes an error with the message `Programmer error: Cannot create Invalid
ValidationResult from an empty error vector` when given an empty error vector.

### ValidationError

An opaque type with the following accessors:

* `message`: human-readable description.
* `fieldPath`: path to the field, for example `user.address.street`.
* `code`: optional application-specific error code.
* `severity`: optional severity string.
* `expected` and `actual`: optional descriptions of the expected and received values.
* `children`: nested errors for structured reporting.

### Validator[A]

```scala
import net.ghoula.valar.ValidationResult

trait Validator[A] {
  def validate(a: A): ValidationResult[A]
}
```

Validators are derived at compile time with `Validator.derive`, which accepts case classes, enums, and sealed
hierarchies. Derivation requires a given `Validator` in scope for every field type of every product case; if one is
missing, compilation fails. The "Built-in validators" section lists the types that are covered out of the box.

## Built-in validators

Valar covers the types below out of the box: pass-through `Validator` instances for scalars, Java types, and
collections, and derivation for tuples, intersections, and unions. Constraints are opt-in through `ValidationHelpers`.

Supported types:

* Scala primitives: Int, String, Boolean, Long, Double, Float, Byte, Short, Char, Unit.
* Other Scala types: BigInt, BigDecimal, Symbol.
* Java types: UUID, Instant, LocalDate, LocalDateTime, ZonedDateTime, LocalTime, Duration.
* Collections: Option, List, Vector, Seq, Set, Array, ArraySeq, Map.
* Tuples: regular and named tuples.
* Intersections (`A & B`) and unions (`A | B`).

Constraint helpers in `ValidationHelpers`:

```scala
import net.ghoula.valar.ValidationHelpers.*

// Define constrained validators when you need them
given Validator[Int] with {
  def validate(i: Int) = nonNegativeInt(i)
}

given Validator[String] with {
  def validate(s: String) = nonEmpty(s)
}
```

Available helpers: `nonEmpty`, `nonNegativeInt`, `finiteFloat`, `finiteDouble`, `minLengthValidator`,
`maxLengthValidator`, `regexMatch`, `inRange`, `oneOf`, `required`, `optional`, `optionValidator`.

## ValidationObserver

`ValidationObserver` receives validation results without changing them. It is the extension point for logging,
metrics, and auditing.

```scala
trait ValidationObserver {
  def onResult[A](result: ValidationResult[A]): Unit
}
```

`observe()` calls the `ValidationObserver` in scope and returns the same `ValidationResult`, so it composes with
`map`, `flatMap`, and `translateErrors`. The default `noOpObserver` has an empty `onResult`.

```scala
import net.ghoula.valar.*
import org.slf4j.LoggerFactory

// Define a custom observer that logs validation results
given loggingObserver: ValidationObserver with {
  private val logger = LoggerFactory.getLogger("ValidationAnalytics")

  def onResult[A](result: ValidationResult[A]): Unit = result match {
    case ValidationResult.Valid(_) =>
      logger.info("Validation succeeded")
    case ValidationResult.Invalid(errors) =>
      logger.warn(s"Validation failed with ${errors.size} errors: ${errors.map(_.message).mkString(", ")}")
  }
}

// Use the observer in your validation flow
val result = Validator[User].validate(user)
  .observe() // The observer's onResult is called here
  .map(validatedUser => validatedUser.copy(name = validatedUser.name.trim))
```

An extension is a trait that extends `ValidationObserver`; it can be passed as a given or mixed into the observer you
register:

```scala
trait MyCustomExtension extends ValidationObserver {
  def onResult[A](result: ValidationResult[A]): Unit = {
    // Your custom logic here
  }
}

// Usage remains the same
val result = Validator[User].validate(user)
  .observe() // Uses your extension
  .map(processUser)
```

## Internationalization with valar-translator

The `valar-translator` module maps validation errors to user-facing messages through the `Translator` typeclass:

```scala
import net.ghoula.valar.*
import net.ghoula.valar.translator.Translator

// In a real application, this would come from a properties file or another i18n system.
val translations: Map[String, String] = Map(
  "validation.string.empty" -> "The field must not be empty.",
  "validation.number.negative" -> "The value cannot be negative.",
  "error.unknown" -> "An unexpected validation error occurred."
)

given myTranslator: Translator with {
  def translate(error: ValidationError): String = {
    // Use the error's `code` to find the right translation key.
    val translationKey = error.code.getOrElse("error.unknown")
    translations.getOrElse(
      translationKey,
      error.message // Fall back to the original message if no translation is found
    )
  }
}

// Use the translator in your validation flow
val result = Validator[User].validate(user)
  .observe() // Optional: observe the raw result first
  .translateErrors() // Translate errors for user presentation
```

The keys are the strings validators put in `ValidationError.code`, such as `validation.string.empty` and
`validation.number.negative`. An error without a code falls back to the `error.unknown` entry. The module keeps
translation out of validation logic: a validator reports a code, and the application decides how to render it.

## Migration guide

For detailed migration instructions, see [MIGRATION.md](https://github.com/hakimjonas/valar/blob/main/MIGRATION.md).

Latest: v0.7.0. Sum type derivation; Scala Native artifacts discontinued.

## Security considerations

The following apply when validating untrusted input.

### Regular expression denial of service (ReDoS)

`regexMatch` accepts either a compiled `Regex` or a pattern string. Passing user-controlled pattern strings is unsafe:
a pathological pattern can take exponential time on some inputs.

```scala
// SAFE - Use pre-compiled regex patterns
val emailPattern = "^[a-zA-Z0-9+_.-]+@[a-zA-Z0-9.-]+$".r
regexMatch(userInput, emailPattern)(_ => "Invalid email")
```

```scala
// UNSAFE - Never pass user-provided patterns!
val userPattern = request.getParameter("pattern")
regexMatch(value, userPattern)(_ => "Invalid")  // ReDoS vulnerability!
```

### Input size limits

`ValidationConfig` bounds collection size:

```scala
import net.ghoula.valar.ValidationConfig

// Untrusted input: 10,000 element limit
given ValidationConfig = ValidationConfig.strict

// The other presets, for reference
val trusted: ValidationConfig = ValidationConfig.permissive
val custom: ValidationConfig = ValidationConfig(maxCollectionSize = Some(5000))
```

When a collection exceeds the configured limit, validation fails before processing any element. This bounds memory and
CPU use on oversized input. `ValidationConfig.default` sets no limits.

`maxNestingDepth` is reserved: the value is stored but no validator reads it, so nesting depth is not bounded.

### Error information disclosure

`ValidationError` includes the expected and actual values. Review messages before returning them to end users:
internal field names and values may be sensitive. The `valar-translator` module can replace messages with
application-defined text.

## Compatibility

* Scala 3.9.x (built and tested against 3.9.0).
* JVM only.
* `valar-core` depends on `io.github.cquiroz:scala-java-time` (compile scope) for the `java.time` types used by the
  built-in validators.

## License

Valar is licensed under the MIT License. See [LICENSE](https://github.com/hakimjonas/valar/blob/main/LICENSE) for
details.
