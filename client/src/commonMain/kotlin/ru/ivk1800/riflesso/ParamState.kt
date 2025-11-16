package ru.ivk1800.riflesso

/**
 * Defines the stability state of a Compose parameter, which determines how its value is
 * compared during recomposition to optimize performance.
 *
 * This enum and its logic are based on the implementation used in the Android Studio
 * Compose plugin for debugging recomposition. The states are designed to be represented
 * in a compact, bit-packed format for efficient transmission and decoding.
 *
 * https://cs.android.com/android-studio/platform/tools/adt/idea/+/mirror-goog-studio-main:compose-ide-plugin/src/com/android/tools/compose/debug/recomposition/ParamState.kt;l=23
 */
@InternalRiflessoApi
enum class ParamState(private val bits: Int) {
    /**
     * Indicates that nothing is certain about the current state of the parameter. It could be
     * different from it was during the last execution, or it could be the same, but it is not known
     * so the current function looking at it must call equals on it in order to find out. This is the
     * only state that can cause the function to spend slot table space in order to look at it.
     */
    Uncertain( 0b000),

    /**
     * This indicates that the value is known to be the same since the last time the function was
     * executed. There is no need to store the value in the slot table in this case because the
     * calling function will *always* know whether the value was the same or different as it was in
     * the previous execution.
     */
    Same(0b001),

    /**
     * This indicates that the value is known to be different since the last time the function was
     * executed. There is no need to store the value in the slot table in this case because the
     * calling function will *always* know whether the value was the same or different as it was in
     * the previous execution.
     */
    Different(0b010),

    /**
     * This indicates that the value is known to *never change* for the duration of the running
     * program.
     */
    Static(0b011),

    /** If the msb is set, it is unstable. Lower bits are ignored. */
    Unstable100(0b100),
    Unstable101(0b101),
    Unstable110(0b110),
    Unstable111(0b111),
    ;

    companion object {
        private val STATES = entries.sortedBy { it.bits }

        /** Returns the decoded param states of [values]. */
        fun decode(values: List<Int>): List<ParamState> {
            val states = mutableListOf<ParamState>()
            values.forEach {
                var bits = it and 0x7fff_ffff // ignore msb

                // drop lsb
                bits = bits shr 1

                var cnt = SLOTS_PER_INT
                while (cnt != 0) {
                    val decoded = STATES[bits and 0b111]
                    bits = bits shr 3
                    states.add(decoded)
                    cnt--
                }
            }

            return states
        }
    }
}

private const val SLOTS_PER_INT = 10
