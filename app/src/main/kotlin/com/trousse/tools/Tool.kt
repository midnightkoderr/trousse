package com.trousse.tools

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.trousse.R

enum class ToolCategory(@param:StringRes val title: Int) {
    MEASURE(R.string.category_measure),
    LIGHT(R.string.category_light),
    AUDIO(R.string.category_audio),
    CONVERTERS(R.string.category_converters),
    TIME(R.string.category_time),
}

/** All tools, in the order of the dashboard. [id] is stored in favorites and shortcuts, so it must never change. */
enum class Tool(
    val id: String,
    val category: ToolCategory,
    @param:StringRes val title: Int,
    @param:StringRes val description: Int,
    @param:StringRes val keywords: Int,
    @param:DrawableRes val icon: Int,
) {
    RULER(
        id = "ruler",
        category = ToolCategory.MEASURE,
        title = R.string.tool_ruler,
        description = R.string.tool_ruler_description,
        keywords = R.string.tool_ruler_keywords,
        icon = R.drawable.ic_ruler,
    ),
    LEVEL(
        id = "level",
        category = ToolCategory.MEASURE,
        title = R.string.tool_level,
        description = R.string.tool_level_description,
        keywords = R.string.tool_level_keywords,
        icon = R.drawable.ic_level,
    ),
    PROTRACTOR(
        id = "protractor",
        category = ToolCategory.MEASURE,
        title = R.string.tool_protractor,
        description = R.string.tool_protractor_description,
        keywords = R.string.tool_protractor_keywords,
        icon = R.drawable.ic_protractor,
    ),
    COMPASS(
        id = "compass",
        category = ToolCategory.MEASURE,
        title = R.string.tool_compass,
        description = R.string.tool_compass_description,
        keywords = R.string.tool_compass_keywords,
        icon = R.drawable.ic_compass,
    ),
    FLASHLIGHT(
        id = "flashlight",
        category = ToolCategory.LIGHT,
        title = R.string.tool_flashlight,
        description = R.string.tool_flashlight_description,
        keywords = R.string.tool_flashlight_keywords,
        icon = R.drawable.ic_flashlight,
    ),
    MAGNIFIER(
        id = "magnifier",
        category = ToolCategory.LIGHT,
        title = R.string.tool_magnifier,
        description = R.string.tool_magnifier_description,
        keywords = R.string.tool_magnifier_keywords,
        icon = R.drawable.ic_magnifier,
    ),
    MIRROR(
        id = "mirror",
        category = ToolCategory.LIGHT,
        title = R.string.tool_mirror,
        description = R.string.tool_mirror_description,
        keywords = R.string.tool_mirror_keywords,
        icon = R.drawable.ic_mirror,
    ),
    COLOR_PICKER(
        id = "color_picker",
        category = ToolCategory.LIGHT,
        title = R.string.tool_color_picker,
        description = R.string.tool_color_picker_description,
        keywords = R.string.tool_color_picker_keywords,
        icon = R.drawable.ic_color_picker,
    ),
    SOUND_METER(
        id = "sound_meter",
        category = ToolCategory.AUDIO,
        title = R.string.tool_sound_meter,
        description = R.string.tool_sound_meter_description,
        keywords = R.string.tool_sound_meter_keywords,
        icon = R.drawable.ic_sound_meter,
    ),
    TUNER(
        id = "tuner",
        category = ToolCategory.AUDIO,
        title = R.string.tool_tuner,
        description = R.string.tool_tuner_description,
        keywords = R.string.tool_tuner_keywords,
        icon = R.drawable.ic_tuner,
    ),
    TONE(
        id = "tone",
        category = ToolCategory.AUDIO,
        title = R.string.tool_tone,
        description = R.string.tool_tone_description,
        keywords = R.string.tool_tone_keywords,
        icon = R.drawable.ic_tone,
    ),
    CONVERTER(
        id = "converter",
        category = ToolCategory.CONVERTERS,
        title = R.string.tool_converter,
        description = R.string.tool_converter_description,
        keywords = R.string.tool_converter_keywords,
        icon = R.drawable.ic_converter,
    ),
    STOPWATCH(
        id = "stopwatch",
        category = ToolCategory.TIME,
        title = R.string.tool_stopwatch,
        description = R.string.tool_stopwatch_description,
        keywords = R.string.tool_stopwatch_keywords,
        icon = R.drawable.ic_stopwatch,
    ),
    QR_ALARM(
        id = "qr_alarm",
        category = ToolCategory.TIME,
        title = R.string.tool_qr_alarm,
        description = R.string.tool_qr_alarm_description,
        keywords = R.string.tool_qr_alarm_keywords,
        icon = R.drawable.ic_qr_alarm,
    ),
    ;

    companion object {
        fun fromId(id: String?): Tool? = entries.find { it.id == id }
    }
}
