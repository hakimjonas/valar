# Valar design

This document explains the technical design choices in Valar and how Scala 3's type system enables its implementation.

## Typeclass derivation: Scala 2 and Scala 3

### Scala 2 approach

In Scala 2, automatic typeclass derivation required external libraries:

**Shapeless** - Generic programming via HLists:
```scala
import shapeless._

trait Validator[A] {
  def validate(a: A): ValidationResult[A]
}

object Validator {
  // Derive using Generic and HList machinery
  implicit def deriveHNil: Validator[HNil] = ...
  implicit def deriveHCons[H, T <: HList](
    implicit hv: Validator[H], tv: Validator[T]
  ): Validator[H :: T] = ...
  implicit def deriveGeneric[A, R](
    implicit gen: Generic.Aux[A, R], rv: Validator[R]
  ): Validator[A] = ...
}
```

Problems:
- Complex implicit resolution chains
- Slow compile times for large case classes
- Cryptic error messages ("could not find implicit value for...")
- Runtime overhead from HList conversions

**Magnolia** - Macro-based derivation:
```scala
import magnolia1._

object Validator extends AutoDerivation[Validator] {
  def join[A](ctx: CaseClass[Validator, A]): Validator[A] = new Validator[A] {
    def validate(a: A) = {
      ctx.parameters.foldLeft(ValidationResult.Valid(a)) { (acc, param) =>
        // validate each parameter
      }
    }
  }
}
```

Better than Shapeless but still:
- Requires macro annotation or explicit derivation calls
- Limited compile-time introspection
- Error messages still opaque

### Scala 3 approach

Scala 3 derives typeclasses at compile time with two facilities, and Valar uses both:

1. Mirrors, which expose the case class and enum structure as types.
2. Inline and quotes, which generate and type-check the validator code.

Valar's implementation:

```scala
import scala.deriving.Mirror
import scala.quoted.*

object Validator {
  // User-facing API: works for products and sums
  inline def derive[T](using m: Mirror.Of[T]): Validator[T] =
    inline m match {
      case p: Mirror.ProductOf[T] => deriveProduct[T](using p)
      case s: Mirror.SumOf[T] => deriveSum[T](using s)
    }

  inline def deriveProduct[T](using m: Mirror.ProductOf[T]): Validator[T] =
    ${ deriveSyncValidatorImpl[T, m.MirroredElemTypes, m.MirroredElemLabels]('m) }

  inline def deriveSum[T](using m: Mirror.SumOf[T]): Validator[T] =
    ${ deriveSyncSumValidatorImpl[T, m.MirroredElemTypes, m.MirroredElemLabels]('m) }

  // Compile-time implementation
  private def deriveSyncValidatorImpl[T: Type, Elems <: Tuple: Type, Labels <: Tuple: Type](
    m: Expr[Mirror.ProductOf[T]]
  )(using q: Quotes): Expr[Validator[T]] = {
    // Extract field names and types at compile time
    // Generate validation code for each field
    // Return fully inlined validator
  }
}
```

Consequences:

- Derivation runs at compile time. The generated validator reads fields directly; no runtime reflection is involved.
- A missing field validator is reported at compile time, with the name and type of each missing field.
- Case class fields are read with `Select.unique`, so no HList conversion and no cast to `Any` is involved.
- The compiler type-checks the generated code.

Sum derivation walks the mirror's element types. Parameterless enums produce a pass-through validator. Product cases
dispatch on `Mirror.SumOf.ordinal`; each case uses the `Validator` summoned for that case type, or a product validator
derived from its fields. An ordinal that matches no case yields `Invalid` with an `Invalid sum ordinal` error instead of
a `MatchError`.

### Compile-time validation

Valar validates that all required validators exist before generating code:

```scala
// If you write:
case class User(name: String, age: Int, data: MyCustomType)
given Validator[User] = Validator.derive

// And MyCustomType has no Validator, you get:
// error: Cannot derive Validator for User: missing validators for 1 field(s).
//   - Field 'data' of type MyCustomType
//     Add: given Validator[MyCustomType] = ...
```

This is implemented by checking `Expr.summon[Validator[FieldType]]` for each field at compile time and collecting all failures before reporting.

## Architecture

### Core types

```
ValidationResult[+A]
├── Valid(value: A)
└── Invalid(errors: Vector[ValidationError])

Validator[A]           - Synchronous validation
AsyncValidator[A]      - Asynchronous validation (Future-based)
ValidationObserver     - Side-effect hook for logging/metrics
ValidationConfig       - Runtime configuration (collection limits)
```

### Field access strategy

Valar uses different strategies depending on the type being validated:

| Type | Strategy | Cast Required |
|------|----------|---------------|
| Case class | `Select.unique(term, fieldName)` | No |
| Regular tuple | `Select.unique(term, "_N")` | No |
| Named tuple | `productElement(index)` | Yes (matches stdlib) |

The named tuple row follows the Scala 3 standard library, which reads named tuple fields with `productElement` and casts the result.

### Error accumulation

By default, Valar accumulates all errors rather than failing fast:

```scala
// zip combines results, accumulating errors
val result = validateName(name).zip(validateAge(age)).zip(validateEmail(email))

// flatMap is fail-fast (stops on first error)
val result = for {
  n <- validateName(name)
  a <- validateAge(age)
  e <- validateEmail(email)
} yield User(n, a, e)
```

The `Invalid` case uses `Vector[ValidationError]` for efficient concatenation during accumulation.

## Why inline metaprogramming

Valar uses Scala 3's inline metaprogramming (quotes/reflect API) rather than runtime reflection because:

1. No runtime type inspection or reflection calls.
2. The compiler checks the generated code.
3. Missing validators are caught at compile time.
4. The compiler can inline and optimize the generated code.

The quotes/reflect API replaced Scala 2's `scala.reflect` macros for compile-time code generation.
