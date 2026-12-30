package com.trousse.tools

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.IconCompat
import com.trousse.MainActivity
import com.trousse.R

/** Home screen shortcuts that open a single tool. */
object ToolShortcuts {
    private const val ACTION_OPEN_TOOL = "com.trousse.action.OPEN_TOOL"
    private const val EXTRA_TOOL = "tool"

    fun isSupported(context: Context): Boolean = ShortcutManagerCompat.isRequestPinShortcutSupported(context)

    /** Asks the launcher to pin [tool]. The launcher then asks the user to confirm. */
    fun requestPin(context: Context, tool: Tool) {
        val title = context.getString(tool.title)
        val shortcut = ShortcutInfoCompat.Builder(context, tool.id)
            .setShortLabel(title)
            .setLongLabel(title)
            .setIcon(IconCompat.createWithAdaptiveBitmap(drawIcon(context, tool)))
            .setIntent(openIntent(context, tool))
            .build()
        ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
    }

    fun openIntent(context: Context, tool: Tool): Intent = Intent(context, MainActivity::class.java)
        .setAction(ACTION_OPEN_TOOL)
        .putExtra(EXTRA_TOOL, tool.id)

    /** The tool that a shortcut's [intent] opens, or null for any other intent. */
    fun toolOf(intent: Intent?): Tool? =
        intent?.takeIf { it.action == ACTION_OPEN_TOOL }?.let { Tool.fromId(it.getStringExtra(EXTRA_TOOL)) }

    /** Launchers can't tint an icon, so the shortcut gets the white symbol on the color of the app icon. */
    private fun drawIcon(context: Context, tool: Tool): Bitmap {
        // Adaptive icons are 108 dp, of which the launcher's mask always keeps the middle 66 dp
        val size = (108 * context.resources.displayMetrics.density).toInt()
        val inset = size / 3
        val bitmap = createBitmap(size, size)
        val canvas = Canvas(bitmap)
        canvas.drawColor(context.getColor(R.color.ic_launcher_background))
        context.getDrawable(tool.icon)?.mutate()?.apply {
            setTint(Color.WHITE)
            setBounds(inset, inset, size - inset, size - inset)
            draw(canvas)
        }
        return bitmap
    }
}
