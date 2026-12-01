package net.ghoula.valar

/** Configuration for validation behavior, particularly for security and performance limits.
  *
  * The configuration bounds validation work when input is untrusted: an oversized collection fails
  * before any element is validated, so memory and CPU use stay bounded.
  *
  * ==Security Considerations==
  *
  * When validating data from untrusted sources (user input, external APIs), set
  * [[ValidationConfig#maxCollectionSize]], or use [[ValidationConfig.strict]], which sets it to
  * 10,000. Without a limit, a large collection is validated element by element.
  *
  * @example
  *   {{{
  * // For trusted, internal data - no limits
  * given ValidationConfig = ValidationConfig.default
  *
  * // For untrusted user input - 10,000 element limit
  * given ValidationConfig = ValidationConfig.strict
  *
  * // Validate with limits in scope
  * val result = Validator[UserData].validate(untrustedInput)
  *   }}}
  *
  * @param maxCollectionSize
  *   Maximum number of elements allowed in a collection (List, Vector, Set, Map, etc.). If a
  *   collection exceeds this size, validation fails immediately without processing elements. `None`
  *   means unlimited (use with caution for untrusted input).
  * @param maxNestingDepth
  *   Reserved. The value is stored but no validator reads it yet, so nesting depth is not bounded.
  *   `None` means no limit is configured.
  */
final case class ValidationConfig(
  maxCollectionSize: Option[Int] = None,
  maxNestingDepth: Option[Int] = None
) {

  /** Validates that a collection size is within the configured limit.
    *
    * @param size
    *   The size of the collection to check
    * @param collectionType
    *   Description of the collection type for error messages
    * @return
    *   Valid(size) if within limits, or Invalid with a security-focused error
    */
  def checkCollectionSize(size: Int, collectionType: String): ValidationResult[Int] = {
    maxCollectionSize match {
      case Some(max) if size > max =>
        ValidationResult.invalid(
          ValidationErrors.ValidationError(
            message =
              s"$collectionType size ($size) exceeds maximum allowed size ($max). This limit protects against memory exhaustion attacks.",
            code = Some("validation.security.collection_too_large"),
            severity = Some("Error"),
            expected = Some(s"size <= $max"),
            actual = Some(size.toString)
          )
        )
      case _ => ValidationResult.Valid(size)
    }
  }
}

object ValidationConfig {

  /** Default configuration with no limits.
    *
    * Suitable for trusted input only. For untrusted input, use [[ValidationConfig.strict]] or set
    * `maxCollectionSize` explicitly.
    */
  inline given default: ValidationConfig = ValidationConfig()

  /** Preset for untrusted input: at most 10,000 elements in a collection.
    *
    * Sets `maxCollectionSize`. `maxNestingDepth` stays `None` because no validator reads it.
    */
  def strict: ValidationConfig = ValidationConfig(maxCollectionSize = Some(10000))

  /** Preset for internal, trusted data: at most 1,000,000 elements in a collection.
    *
    * Sets `maxCollectionSize`. `maxNestingDepth` stays `None` because no validator reads it.
    */
  def permissive: ValidationConfig = ValidationConfig(maxCollectionSize = Some(1000000))
}
