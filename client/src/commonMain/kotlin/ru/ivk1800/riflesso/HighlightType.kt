package ru.ivk1800.riflesso

/**
 * Defines the types of highlights that can be applied to code.
 *
 * This enum is used to categorize the reason for a highlight, such as a recomposition
 * or a skipped recomposition, allowing for different visual representations.
 */
@InternalRiflessoApi
enum class HighlightType {
    /**
     * Indicates that the highlighted code block is being recomposed.
     */
    Recomposition,

    /**
     * Indicates that the recomposition for the highlighted code block was skipped.
     */
    Skip,
}
