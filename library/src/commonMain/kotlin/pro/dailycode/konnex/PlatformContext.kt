package pro.dailycode.konnex

/**
 * Platform-specific context required to initialize [KonneX].
 *
 * On Android, wrap an Android [android.content.Context].
 * On other platforms, use the no-argument constructor.
 *
 * @since 1.0.0
 */
public expect class PlatformContext
