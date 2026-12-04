package com.lbh.studiotodo

import com.intellij.openapi.util.ScalableIcon
import com.intellij.ui.ColorUtil
import com.intellij.util.IconUtil
import com.intellij.util.ui.GraphicsUtil
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import java.awt.Color
import java.awt.Component
import java.awt.Font
import java.awt.Graphics
import javax.swing.Icon
import kotlin.math.roundToInt

internal class TodoCountIcon(
    private val baseIcon: Icon,
    private val text: String,
    private val iconScale: Float = 1f,
) : ScalableIcon {
    private val icon = if (iconScale == 1f) baseIcon else IconUtil.scale(baseIcon, null, iconScale)

    override fun getScale(): Float = iconScale

    override fun scale(scaleFactor: Float): Icon = TodoCountIcon(baseIcon, text, scaleFactor)

    override fun getIconWidth(): Int = icon.iconWidth

    override fun getIconHeight(): Int = icon.iconHeight

    override fun paintIcon(component: Component?, graphics: Graphics, x: Int, y: Int) {
        val iconWidth = icon.iconWidth
        val iconHeight = icon.iconHeight
        icon.paintIcon(component, graphics, x, y)
        val badge = graphics.create(x, y, iconWidth, iconHeight)
        try {
            GraphicsUtil.setupAntialiasing(badge)
            val badgeHeight = (minOf(iconWidth, iconHeight) * 0.62f).roundToInt().coerceAtLeast(1)
            badge.font = UIUtil.getLabelFont().deriveFont(Font.BOLD, badgeHeight * 0.85f)
            val metrics = badge.fontMetrics
            val textWidth = metrics.stringWidth(text)
            val badgeWidth = maxOf(badgeHeight, textWidth + badgeHeight / 3).coerceAtMost(iconWidth)
            val badgeX = iconWidth - badgeWidth
            val badgeY = iconHeight - badgeHeight
            val background = JBUI.CurrentTheme.IconBadge.INFORMATION
            badge.color = background
            badge.fillRoundRect(badgeX, badgeY, badgeWidth, badgeHeight, badgeHeight, badgeHeight)
            badge.color = if (ColorUtil.isDark(background)) Color.WHITE else Color.BLACK
            val textX = badgeX + (badgeWidth - textWidth) / 2
            val textBaseline = badgeY + (badgeHeight + metrics.ascent - metrics.descent) / 2
            badge.drawString(text, textX, textBaseline)
        } finally {
            badge.dispose()
        }
    }
}
