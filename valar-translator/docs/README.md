# valar-translator

[![Maven Central](https://img.shields.io/maven-central/v/net.ghoula/valar-translator_3?label=maven-central&style=flat-square)](https://central.sonatype.com/artifact/net.ghoula/valar-translator_3)
[![Scala CI and GitHub Release](https://github.com/hakimjonas/valar/actions/workflows/scala.yml/badge.svg)](https://github.com/hakimjonas/valar/actions/workflows/scala.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg?style=flat-square)](https://opensource.org/licenses/MIT)

`valar-translator` turns validation errors into localized messages. A `Translator` maps a `ValidationError` to a
`String`, and `ValidationResult.translateErrors()` applies the `Translator` in scope.

## Installation

```scala
libraryDependencies += "net.ghoula" %% "valar-translator" % "0.7.0"
```

## Usage

Implement `Translator` as a given. The usual implementation looks up the error's `code` in a resource bundle and falls
back to `message`:

```scala
import net.ghoula.valar.translator.Translator
import net.ghoula.valar.ValidationErrors.ValidationError

// In a real application, this would come from a properties file or another i18n system.
val translations: Map[String, String] = Map(
  "validation.string.empty"   -> "The field must not be empty.",
  "validation.number.negative" -> "The value cannot be negative.",
  "error.unknown"         -> "An unexpected validation error occurred."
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
```

The keys are the strings validators put in `ValidationError.code`, such as `validation.string.empty` and
`validation.number.negative`. An error without a code falls back to `error.unknown`.

Call `translateErrors()` on the result:

```scala
val result = Validator[User].validate(someData) // An Invalid ValidationResult
val translatedResult = result.translateErrors()

// translatedResult contains the same errors with translated messages
```

`translateErrors()` keeps the `Valid`/`Invalid` shape, the field paths, and the codes; only `message` changes. Child
errors are copied unchanged, so nested messages stay in the original language.

## Combining with an observer

`observe()` and `translateErrors()` are independent extension methods on `ValidationResult`, so they chain in either
order. Observing first lets the observer see the original message:

```scala
// A ValidationObserver that records metrics
given metricsObserver: ValidationObserver with {
  def onResult[A](result: ValidationResult[A]): Unit = {
    // Record validation metrics
  }
}

given myTranslator: Translator with {
  def translate(error: ValidationError): String = {
    // Translate errors using your i18n system
  }
}

val result = Validator[User].validate(invalidUser)
  .observe()          // The observer sees the raw result
  .translateErrors()  // The caller gets translated messages
```

## Compatibility

Built for Scala 3.9.x on the JVM. The main README has the full compatibility statement.
