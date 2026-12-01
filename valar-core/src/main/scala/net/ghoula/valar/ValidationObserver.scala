package net.ghoula.valar
import net.ghoula.valar.ValidationResult

/** A hook invoked on validation results.
  *
  * Implement this trait and provide the instance as a `given` to observe every result passed to
  * `observe()`. Typical uses are logging, metrics, and auditing. The observer receives the result
  * and does not change it: `observe()` returns the same `ValidationResult`.
  *
  * [[ValidationObserver.noOpObserver]] is the default instance and does nothing.
  *
  * @see
  *   [[ValidationObserver.noOpObserver]] for the default implementation.
  *
  * @example
  *   Building a simple extension for validation logging:
  *   {{{
  *   import org.slf4j.LoggerFactory
  *
  *   // 1. Define your extension by implementing ValidationObserver
  *   given loggingObserver: ValidationObserver with {
  *     private val logger = LoggerFactory.getLogger("ValidationAnalytics")
  *
  *     def onResult[A](result: ValidationResult[A]): Unit = result match {
  *       case ValidationResult.Valid(_) =>
  *         logger.info("Validation succeeded.")
  *       case ValidationResult.Invalid(errors) =>
  *         logger.warn(s"Validation failed with ${errors.size} errors: ${errors.map(_.message).mkString(", ")}")
  *     }
  *   }
  *
  *   // 2. Use your extension with the standard observe() pattern
  *   val result = someValidation().observe() // The observer is automatically used
  *
  *   // 3. Extensions compose cleanly with other Valar features
  *   val processedResult = someValidation()
  *     .observe() // Trigger logging/metrics through your observer
  *     .map(transform)
  *     // Can be chained with other extensions like translator
  *   }}}
  *
  * Creating a reusable extension module:
  * {{{
  *   // Define a specialized observer for metrics collection
  *   trait MetricsObserver extends ValidationObserver {
  *     def recordMetric(name: String, value: Double): Unit
  *
  *     def onResult[A](result: ValidationResult[A]): Unit = result match {
  *       case ValidationResult.Valid(_) =>
  *         recordMetric("validation.success", 1.0)
  *       case ValidationResult.Invalid(errors) =>
  *         recordMetric("validation.failure", 1.0)
  *         recordMetric("validation.error.count", errors.size.toDouble)
  *     }
  *   }
  *
  *   // Concrete implementation for a specific metrics library
  *   given PrometheusMetricsObserver: MetricsObserver with {
  *     def recordMetric(name: String, value: Double): Unit = {
  *       // Implementation using Prometheus client
  *     }
  *   }
  * }}}
  */
trait ValidationObserver {

  /** A callback executed for each `ValidationResult` passed to the `observe` method.
    *
    * Implementations of this method can inspect the result and trigger side effects, such as
    * writing to a log, incrementing a metrics counter, or sending an alert. This method should not
    * throw exceptions.
    *
    * @tparam A
    *   The type of the value within the ValidationResult.
    * @param result
    *   The `ValidationResult` to be observed.
    */
  def onResult[A](result: ValidationResult[A]): Unit
}

object ValidationObserver {

  /** The default observer. Its `onResult` is an empty method.
    *
    * It is an `inline given`, so the call is inlined at the use site.
    */
  inline given noOpObserver: ValidationObserver with {
    def onResult[A](result: ValidationResult[A]): Unit = () // No operation
  }
}

extension [A](vr: ValidationResult[A]) {

  /** Calls `onResult` on the `ValidationObserver` in scope and returns this result unchanged.
    *
    * Use it to run side effects on a result without changing the result, and chain `map`,
    * `flatMap`, or `translateErrors` afterwards.
    *
    * @param observer
    *   The `ValidationObserver` instance in scope.
    * @return
    *   This `ValidationResult`, unmodified.
    * @example
    *   {{{ import net.ghoula.valar.Validator import net.ghoula.valar.ValidationResult
    *
    * def validateUsername(name: String): ValidationResult[String] = ???
    *
    * // Assuming a `given ValidationObserver` is in scope val result =
    * validateUsername("test-user") .observe() // The observer's onResult is called here
    * .map(_.toUpperCase) }}}
    */
  inline def observe()(using observer: ValidationObserver): ValidationResult[A] = {
    observer.onResult(vr)
    vr
  }
}
