package net.ghoula.valar

import munit.FunSuite

import net.ghoula.valar.ValidationErrors.ValidationError

enum Status {
  case Active, Inactive
}

enum Shape {
  case Circle(radius: Double)
  case Rectangle(width: Double, height: Double)
}

sealed trait Payment
case class Card(number: String) extends Payment
case class Cash(amount: Double) extends Payment

enum Action {
  case Move(x: Int, y: Int)
  case Stop
}

class SumValidatorSpec extends FunSuite {

  test("Parameterless enum validator should return Valid immediately") {
    val validator = Validator.derive[Status]
    assertEquals(validator.validate(Status.Active), ValidationResult.Valid(Status.Active))
    assertEquals(validator.validate(Status.Inactive), ValidationResult.Valid(Status.Inactive))
  }

  test("ADT enum validator should validate product case fields") {
    given Validator[Double] with {
      def validate(d: Double): ValidationResult[Double] =
        if (d > 0.0) ValidationResult.Valid(d)
        else ValidationResult.invalid(ValidationError("Must be positive"))
    }

    val validator = Validator.derive[Shape]

    val validCircle: Shape = Shape.Circle(5.0)
    assertEquals(validator.validate(validCircle), ValidationResult.Valid(validCircle))

    val invalidCircle: Shape = Shape.Circle(-1.0)
    val circleRes = validator.validate(invalidCircle)
    assert(circleRes.isInvalid)

    val validRect: Shape = Shape.Rectangle(3.0, 4.0)
    assertEquals(validator.validate(validRect), ValidationResult.Valid(validRect))

    val invalidRect: Shape = Shape.Rectangle(-3.0, 4.0)
    val rectRes = validator.validate(invalidRect)
    assert(rectRes.isInvalid)
  }

  test("Sealed trait hierarchy validator should dispatch to variant validators") {
    given Validator[String] with {
      def validate(s: String): ValidationResult[String] =
        if (s.nonEmpty) ValidationResult.Valid(s)
        else ValidationResult.invalid(ValidationError("String must not be empty"))
    }

    given Validator[Double] with {
      def validate(d: Double): ValidationResult[Double] =
        if (d >= 0.0) ValidationResult.Valid(d)
        else ValidationResult.invalid(ValidationError("Amount must be non-negative"))
    }

    val validator = Validator.derive[Payment]

    val validCard: Payment = Card("1234")
    assertEquals(validator.validate(validCard), ValidationResult.Valid(validCard))

    val invalidCard: Payment = Card("")
    assert(validator.validate(invalidCard).isInvalid)

    val validCash: Payment = Cash(10.0)
    assertEquals(validator.validate(validCash), ValidationResult.Valid(validCash))

    val invalidCash: Payment = Cash(-5.0)
    assert(validator.validate(invalidCash).isInvalid)
  }

  test("Mixed ADT (parameterless case and product case)") {
    given Validator[Int] with {
      def validate(i: Int): ValidationResult[Int] =
        if (i >= 0) ValidationResult.Valid(i)
        else ValidationResult.invalid(ValidationError("Must be non-negative"))
    }

    val validator = Validator.derive[Action]

    val stop: Action = Action.Stop
    assertEquals(validator.validate(stop), ValidationResult.Valid(stop))

    val validMove: Action = Action.Move(1, 2)
    assertEquals(validator.validate(validMove), ValidationResult.Valid(validMove))

    val invalidMove: Action = Action.Move(-1, 2)
    assert(validator.validate(invalidMove).isInvalid)
  }

  test("AsyncValidator for sums should validate asynchronously") {
    import scala.concurrent.ExecutionContext.Implicits.global

    val statusValidator = AsyncValidator.derive[Status]
    statusValidator.validateAsync(Status.Active).map { res =>
      assertEquals(res, ValidationResult.Valid(Status.Active))
    }

    val shapeValidator = AsyncValidator.derive[Shape]
    val circle: Shape = Shape.Circle(3.0)
    shapeValidator.validateAsync(circle).map { res =>
      assertEquals(res, ValidationResult.Valid(circle))
    }
  }
}
