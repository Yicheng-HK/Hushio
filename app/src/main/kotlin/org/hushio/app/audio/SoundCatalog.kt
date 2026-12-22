package org.hushio.app.audio

import androidx.annotation.RawRes
import org.hushio.app.R
import org.hushio.app.state.SoundCategory

data class SoundSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: SoundCategory,
    val iconKey: String,
    @param:RawRes val rawRes: Int,
    val defaultVolume: Float = 0.55f,
)

object SoundCatalog {
    val All: List<SoundSpec> = listOf(
        SoundSpec("umbrella_rain", "伞上雨声", "细密雨滴 · 自然", SoundCategory.Nature, "rain", R.raw.umbrella_rain, 0.70f),
        SoundSpec("heavy_rain", "夜雨倾盆", "饱满雨声 · 夜晚", SoundCategory.Night, "rain", R.raw.heavy_rain, 0.55f),
        SoundSpec("thunder", "远雷低鸣", "低频雷声 · 夜晚", SoundCategory.Night, "thunder", R.raw.thunder, 0.42f),
        SoundSpec("campfire", "林间篝火", "温暖噼啪 · 夜晚", SoundCategory.Night, "star", R.raw.campfire, 0.60f),
        SoundSpec("forest_birds", "森林鸟鸣", "晨间林野 · 自然", SoundCategory.Nature, "wave", R.raw.forest_birds, 0.50f),
        SoundSpec("wind", "轻风拂过", "柔和风声 · 自然", SoundCategory.Nature, "wind", R.raw.wind, 0.55f),
        SoundSpec("windmill", "旷野风车", "宽阔空气 · 自然", SoundCategory.Nature, "wind", R.raw.windmill, 0.48f),
        SoundSpec("snow_walking", "雪地漫步", "酥脆踏雪 · 夜晚", SoundCategory.Night, "snow", R.raw.snow_walking, 0.45f),
        SoundSpec("rowing", "湖面划船", "轻柔水声 · 自然", SoundCategory.Nature, "wave", R.raw.rowing, 0.55f),
        SoundSpec("drifting", "静水流深", "漂流氛围 · 自然", SoundCategory.Nature, "wave", R.raw.drifting, 0.52f),
        SoundSpec("library", "安静书房", "翻页底噪 · 专注", SoundCategory.Focus, "note", R.raw.library, 0.58f),
        SoundSpec("morning_coffee", "晨间咖啡", "轻柔环境 · 专注", SoundCategory.Focus, "music", R.raw.morning_coffee, 0.48f),
        SoundSpec("office", "静谧办公", "日常白噪 · 专注", SoundCategory.Focus, "focus", R.raw.office, 0.42f),
        SoundSpec("keyboard", "机械键盘", "清脆敲击 · 专注", SoundCategory.Focus, "audio", R.raw.keyboard, 0.45f),
        SoundSpec("typewriter", "复古打字机", "节奏敲击 · 专注", SoundCategory.Focus, "audio", R.raw.typewriter, 0.40f),
        SoundSpec("clock", "时钟滴答", "规律节拍 · 夜晚", SoundCategory.Night, "timer", R.raw.clock, 0.36f),
    )

    private val byId: Map<String, SoundSpec> = All.associateBy { it.id }

    fun find(id: String): SoundSpec? = byId[id]
}
