# valar-munit

[![Maven Central](https://img.shields.io/maven-central/v/net.ghoula/valar-munit_3?label=maven-central&style=flat-square)](https://central.sonatype.com/artifact/net.ghoula/valar-munit_3)
[![Scala CI and GitHub Release](https://github.com/hakimjonas/valar/actions/workflows/scala.yml/badge.svg)](https://github.com/hakimjonas/valar/actions/workflows/scala.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg?style=flat-square)](https://opensource.org/licenses/MIT)

`valar-munit` adds assertions for `ValidationResult` to MUnit. `ValarSuite` extends `FunSuite` with five assertion
helpers, listed below.

## Installation

```scala
libraryDependencies += "net.ghoula" %% "valar-munit" % "0.7.0" % Test
```

## Usage

Extend `ValarSuite` in a test class:

```scala
import net.ghoula.valar.munit.ValarSuite

class MyValidatorSpec extends ValarSuite {
  test("valid data passes validation") {
    val result = MyValidator.validate(validData)
    val value = assertValid(result)

    // Additional assertions on the validated value
    assertEquals(value.name, "Expected Name")
  }
}
```

## Assertion helpers

### assertValid

Asserts that the result is `Valid` and returns the validated value.

```scala
test("valid data passes validation") {
  val result = MyValidator.validate(validData)
  val value = assertValid(result)

  assertEquals(value.id, 123)
}
```

### assertHasOneError

Asserts that the result is `Invalid` with exactly one error and passes that error to the block.

```scala
test("empty name is rejected") {
  val result = User.validate(User("", 25))

  assertHasOneError(result) { error =>
    assertEquals(error.fieldPath, List("name"))
    assert(error.message.contains("empty"))
  }
}
```

### assertHasNErrors

Asserts that the result is `Invalid` with exactly `n` errors and passes the error vector to the block.

```scala
test("multiple specific errors are reported") {
  val result = User.validate(User("", -5))

  assertHasNErrors(result, 2) { errors =>
    assert(errors.exists(_.fieldPath.contains("name")))
    assert(errors.exists(_.fieldPath.contains("age")))
  }
}
```

### assertInvalid

Asserts that the result is `Invalid` and matches a partial function over the error vector. Use it when the assertions
need to destructure the errors:

```scala
test("multiple validation errors are accumulated") {
  val result = User.validate(User("", -5))

  assertInvalid(result) {
    case errors if errors.size == 2 =>
      assert(errors.exists(_.fieldPath.contains("name")))
      assert(errors.exists(_.fieldPath.contains("age")))
  }
}
```

### assertInvalidWith

Asserts that the result is `Invalid` and passes the error vector to a plain function:

```scala
test("validation fails with expected errors") {
  val result = User.validate(User("", -5))

  assertInvalidWith(result) { errors =>
    assertEquals(errors.size, 2)
    assert(errors.exists(_.fieldPath.contains("name")))
    assert(errors.exists(_.fieldPath.contains("age")))
  }
}
```

## Failure messages

`assertValid` and `assertInvalid` print the pretty-printed errors they received when they fail. `assertHasNErrors` and
`assertInvalidWith` report the clue they were given (`"Expected exactly one validation error"` by default) and the
expected and actual error counts.

## Compatibility

Built for Scala 3.9.x on the JVM. The main README has the full compatibility statement.
