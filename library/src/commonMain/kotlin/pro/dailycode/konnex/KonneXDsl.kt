package pro.dailycode.konnex

/**
 * DSL marker for KonneX builder scopes.
 *
 * Prevents accidental access to outer scope members from nested DSL blocks.
 */
@DslMarker
@Target(AnnotationTarget.CLASS)
public annotation class KonneXDsl
