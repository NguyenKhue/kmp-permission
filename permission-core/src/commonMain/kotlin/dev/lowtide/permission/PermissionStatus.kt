package dev.lowtide.permission

/** Where a [Permission] stands, in terms both platforms can express. */
public enum class PermissionStatus {
    /** Never asked: asking will show the system prompt. */
    NotDetermined,

    Granted,

    /** Refused, but asking again may still show the system prompt (Android only). */
    Denied,

    /** Refused for good: only the system Settings app can change it. */
    DeniedPermanently,
    ;

    public val isGranted: Boolean get() = this == Granted
}
