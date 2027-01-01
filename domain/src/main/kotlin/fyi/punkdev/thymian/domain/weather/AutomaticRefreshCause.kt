package fyi.punkdev.thymian.domain.weather

/** What asked for an automatic refresh, recorded when it is refused (specification 7.6 and 8.15). */
enum class AutomaticRefreshCause {
    SCHEDULE,
    REBOOT,
    APP_UPDATE,
}
