package ru.ivk1800.riflesso

@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
@Retention(value = AnnotationRetention.BINARY)
@RequiresOptIn(
    level = RequiresOptIn.Level.ERROR,
    message = "This is an internal Riflesso API that should not be used from outside of Riflesso.",
)
annotation class InternalRiflessoApi
