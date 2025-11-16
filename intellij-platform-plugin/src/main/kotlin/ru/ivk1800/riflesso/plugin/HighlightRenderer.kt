package ru.ivk1800.riflesso.plugin

import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.VisualPosition
import com.intellij.openapi.editor.markup.CustomHighlighterOrder
import com.intellij.openapi.editor.markup.CustomHighlighterRenderer
import com.intellij.openapi.editor.markup.RangeHighlighter
import com.intellij.ui.JBColor
import java.awt.Color
import java.awt.Graphics

/**
 * A custom renderer for highlighting areas in the IntelliJ editor.
 *
 * This class allows drawing colored rectangles over code to visualize
 * specific states, such as "Recomposition" or "Skip".
 * The rendering adapts to the current IDE theme (light/dark) and only draws the visible portion of the editor for performance.
 */
class HighlightRenderer(val editor: Editor) : CustomHighlighterRenderer {

    /**
     * Represents a text area to be highlighted.
     *
     * @param type The type of highlight (e.g., Recomposition or Skip).
     * @param start The starting offset (index) of the area.
     * @param end The ending offset (index) of the area.
     */
    data class Rect(
        val type: Type,
        val start: Int,
        val end: Int,
    ) {
        enum class Type {
            Recomposition,
            Skip,
        }
    }

    private val rectangles = mutableSetOf<Rect>()

    private val darkRecompositionHighlightColor = Color(255, 255, 0, 50)
    private val lightRecompositionHighlightColor = Color(255, 0, 0, 50)

    private val darkSkipHighlightColor = Color(0, 255, 0, 50)
    private val lightSkipHighlightColor = Color(0, 255, 0, 50)

    /**
     * Adds a rectangle to be rendered and updates the editor.
     */
    fun addRectangle(rectangle: Rect) {
        this.rectangles.add(rectangle)
        editor.contentComponent.repaint()
        thisLogger().warn("${this.rectangles.size}")
    }

    /**
     * Removes the specified rectangle and updates the editor.
     */
    fun removeRectangle(rectangle: Rect) {
        this.rectangles.remove(rectangle)
        editor.contentComponent.repaint()
    }

    /**
     * Removes all rectangles and updates the editor.
     */
    fun removeAllRectangles() {
        this.rectangles.clear()
        editor.contentComponent.repaint()
    }

    override fun getOrder(): CustomHighlighterOrder {
        return CustomHighlighterOrder.AFTER_BACKGROUND
    }

    /**
     * The primary rendering method.
     *
     * Iterates through all registered rectangles and renders them.
     * For performance, it only draws the portion of a rectangle that is currently visible in the editor.
     * The color of each rectangle is determined by its type and the current IDE theme.
     */
    override fun paint(
        editor: Editor,
        highlighter: RangeHighlighter,
        graphics: Graphics,
    ) {
        rectangles.forEach { rectangle ->
            paintRect(editor = editor, graphics = graphics, rectangle = rectangle)
        }
    }

    private fun paintRect(editor: Editor, graphics: Graphics, rectangle: Rect) {
        val startBrace = rectangle.start
        val endBrace = rectangle.end

        if (startBrace == -1 || endBrace == -1 || endBrace <= startBrace) return

        val startOffset = startBrace
        val endOffset = endBrace + 1 // inclusive

        // Get the visible range
        val visibleRange = editor.calculateVisibleRange() ?: return
        val visibleStart = visibleRange.startOffset
        val visibleEnd = visibleRange.endOffset

        // Calculate the intersection of ranges
        val highlightStart = maxOf(startOffset, visibleStart)
        val highlightEnd = minOf(endOffset, visibleEnd)
        if (highlightEnd <= highlightStart) return // No intersection, nothing to draw

        val startVisual = editor.offsetToVisualPosition(highlightStart)
        val endVisual = editor.offsetToVisualPosition(highlightEnd)

        val startXY = editor.visualPositionToXY(startVisual)
        val endXY = editor.visualPositionToXY(endVisual)

        val lineHeight = editor.lineHeight

        val isDark = JBColor.isBright() == false

        graphics.color = when (rectangle.type) {
            Rect.Type.Recomposition -> {
                if (isDark) {
                    darkRecompositionHighlightColor
                } else {
                    lightRecompositionHighlightColor
                }
            }
            Rect.Type.Skip -> {
                if (isDark) {
                    darkSkipHighlightColor
                } else {
                    lightSkipHighlightColor
                }
            }
        }

        // Draw only the visible part (accounting for multiple lines)
        if (startXY.y == endXY.y) {
            // Single line
            graphics.fillRect(startXY.x, startXY.y, endXY.x - startXY.x, lineHeight)
        } else {
            // First line
            graphics.fillRect(startXY.x, startXY.y, editor.contentComponent.width - startXY.x, lineHeight)
            // Middle lines
            for (line in startVisual.line + 1 until endVisual.line) {
                val n = VisualPosition(line, startVisual.column)
                val y = editor.visualPositionToXY(n).y
                graphics.fillRect(0, y, editor.contentComponent.width, lineHeight)
            }
            // Last line
            graphics.fillRect(0, endXY.y, endXY.x, lineHeight)
        }
    }
}
