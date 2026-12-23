package com.example.data

import androidx.annotation.DrawableRes
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.R

enum class MediaKind {
    IMAGE,
    VIDEO
}

enum class ImageCreatorMode(val labelAr: String) {
    FREE_DESIGNER("مصمم مجاني"),
    AI_GENERATE("توليد بالذكاء")
}

enum class VoiceStyle(val id: String, val labelAr: String, val speechRate: Float) {
    CALM("calm", "هادئ", 0.86f),
    NORMAL("normal", "طبيعي", 1.0f),
    ENERGETIC("energetic", "حماسي", 1.15f)
}

enum class VoicePitch(val id: String, val labelAr: String, val pitchValue: Float) {
    DEEP("deep", "عميق", 0.88f),
    NORMAL("normal", "متوازن", 1.0f),
    SOFT("soft", "ناعم", 1.12f)
}

@Entity(tableName = "creations")
data class CreationItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val prompt: String,
    val mediaKind: String, // "IMAGE" or "VIDEO"
    val filePath: String,
    val thumbnailPath: String,
    val aspectRatio: String,
    val styleLabel: String = "",
    val durationMs: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
) {
    val isVideo: Boolean get() = mediaKind == MediaKind.VIDEO.name
}

enum class StudioAspectRatio(
    val id: String,
    val labelAr: String,
    val hintAr: String,
    val widthRatio: Float,
    val heightRatio: Float,
    val videoWidth: Int,
    val videoHeight: Int
) {
    SQUARE("1:1", "مربع", "بوست", 1f, 1f, 720, 720),
    REELS("9:16", "ريلز", "تيك توك", 9f, 16f, 720, 1280),
    LANDSCAPE("16:9", "عريض", "يوتيوب", 16f, 9f, 1280, 720),
    PORTRAIT("3:4", "طولي", "ستوري", 3f, 4f, 720, 960),
    CLASSIC("4:3", "كلاسيك", "عرض", 4f, 3f, 960, 720);

    companion object {
        fun fromId(id: String): StudioAspectRatio = entries.find { it.id == id } ?: SQUARE
    }
}

enum class ArtStyle(
    val id: String,
    val labelAr: String,
    val promptModifier: String
) {
    CINEMATIC("cinematic", "سينمائي", "ultra cinematic movie still, dramatic volumetric lighting, 35mm film grain, shallow depth of field, photorealistic"),
    PRODUCT("product", "إعلان تجاري", "luxury commercial studio product photography, sharp reflections, soft rim lighting, clean high-end advertising aesthetic"),
    THREE_D("3d", "ثلاثي الأبعاد", "stylized 3D Pixar-grade render, octane render, soft global illumination, vibrant smooth textures"),
    ANIME("anime", "أنمي", "high quality modern Japanese anime illustration, vibrant cel shading, atmospheric sky, detailed linework"),
    DIGITAL_ART("digital", "فن رقمي", "breathtaking digital concept art, painterly brushstrokes, rich color harmony, imaginative composition"),
    NEON("neon", "نيون مستقبلي", "futuristic cyberpunk aesthetic, glowing neon cyan and warm amber lights, night reflections, atmospheric fog"),
    WATERCOLOR("watercolor", "ألوان مائية", "delicate artistic watercolor painting on textured cotton paper, soft bleeding pigments, poetic lighting"),
    PHOTO("photo", "تصوير واقعي", "authentic documentary photograph, natural golden hour sunlight, crisp lens detail, realistic skin and textures");
}

enum class SceneMotion(
    val id: String,
    val labelAr: String
) {
    ZOOM_IN("zoom_in", "تكبير سينمائي"),
    ZOOM_OUT("zoom_out", "تصغير ناعم"),
    PAN_LEFT("pan_left", "تحريك يسار"),
    PAN_RIGHT("pan_right", "تحريك يمين"),
    STATIC("static", "ثابت")
}

enum class SceneTransition(
    val id: String,
    val labelAr: String
) {
    CROSSFADE("fade", "تلاشي ناعم"),
    SLIDE("slide", "انزلاق"),
    ZOOM_FADE("zoom", "انتقال سينمائي"),
    CUT("cut", "قطع سريع")
}

enum class VideoFilter(
    val id: String,
    val labelAr: String
) {
    NATURAL("natural", "طبيعي"),
    WARM_CINEMA("warm", "سينمائي دافئ"),
    COOL_MOOD("cool", "بارد أنيق"),
    VIVID("vivid", "حيوي"),
    NOIR("noir", "أبيض وأسود")
}

enum class VideoQuality(
    val id: String,
    val labelAr: String,
    val hintAr: String,
    val fps: Int,
    val bitrate: Int,
    val shortSide: Int,
    val longSide: Int,
    val squareSide: Int,
    val portraitShort: Int,
    val portraitLong: Int
) {
    FAST(
        id = "fast",
        labelAr = "سريع",
        hintAr = "تصدير فائق السرعة",
        fps = 18,
        bitrate = 1_800_000,
        shortSide = 480,
        longSide = 848,
        squareSide = 544,
        portraitShort = 480,
        portraitLong = 640
    ),
    BALANCED(
        id = "balanced",
        labelAr = "متوازن",
        hintAr = "جودة وسرعة ممتازة",
        fps = 24,
        bitrate = 2_400_000,
        shortSide = 544,
        longSide = 960,
        squareSide = 640,
        portraitShort = 544,
        portraitLong = 720
    ),
    HIGH(
        id = "high",
        labelAr = "عالي HD",
        hintAr = "أعلى وضوح",
        fps = 24,
        bitrate = 3_600_000,
        shortSide = 720,
        longSide = 1280,
        squareSide = 720,
        portraitShort = 720,
        portraitLong = 960
    )
}

data class VideoScene(
    val id: String,
    val caption: String = "",
    val voiceover: String = "",
    val imagePrompt: String = "",
    val imagePath: String? = null,
    val isGeneratingImage: Boolean = false,
    val generationError: String? = null,
    val durationSec: Float = 3.5f,
    val motion: SceneMotion = SceneMotion.ZOOM_IN,
    val isDesignedSlide: Boolean = false
)

data class StoryboardResult(
    val title: String,
    val hook: String,
    val scenes: List<StoryboardSceneDraft>
)

data class StoryboardSceneDraft(
    val caption: String,
    val voiceover: String,
    val imagePrompt: String,
    val motionHint: String
)

data class StudioTemplate(
    val id: String,
    val titleAr: String,
    val subtitleAr: String,
    val categoryAr: String,
    val promptAr: String,
    val style: ArtStyle,
    val ratio: StudioAspectRatio,
    val forVideo: Boolean,
    @DrawableRes val imageRes: Int
)

val studioTemplates = listOf(
    StudioTemplate(
        id = "perfume_ad",
        titleAr = "إعلان عطر فاخر",
        subtitleAr = "دخان ذهبي وإضاءة استوديو",
        categoryAr = "تجاري",
        promptAr = "زجاجة عطر عود عربي فاخرة على حجر أسود لامع محاطة بدخان ذهبي دافئ وإضاءة سينمائية راقية مع ذرات ذهب متطايرة",
        style = ArtStyle.PRODUCT,
        ratio = StudioAspectRatio.CLASSIC,
        forVideo = false,
        imageRes = R.drawable.img_template_product_1798032372828
    ),
    StudioTemplate(
        id = "desert_oasis",
        titleAr = "واحة المستقبل",
        subtitleAr = "مشهد فيلم خيال علمي",
        categoryAr = "سينمائي",
        promptAr = "واحة زجاجية مستقبلية مضيئة بالأزرق الفيروزي والعنبر الدافئ وسط كثبان رملية ذهبية عند الغسق تحت سماء مليئة بالنجوم تنعكس في بحيرة هادئة",
        style = ArtStyle.CINEMATIC,
        ratio = StudioAspectRatio.LANDSCAPE,
        forVideo = false,
        imageRes = R.drawable.img_template_cinema_1798032374723
    ),
    StudioTemplate(
        id = "coffee_reel",
        titleAr = "ريلز قهوة مختصة",
        subtitleAr = "قصة قصيرة جاهزة للفيديو",
        categoryAr = "فيديو ريلز",
        promptAr = "فيديو ريلز دافئ وشاعري عن تحضير القهوة المختصة في الصباح مع البخار المتصاعد وأشعة الشمس الذهبية",
        style = ArtStyle.PHOTO,
        ratio = StudioAspectRatio.REELS,
        forVideo = true,
        imageRes = R.drawable.img_template_reel_1798032375319
    )
)

val quickImageIdeas = listOf(
    "غروب ذهبي فوق النيل مع مراكب شراعية هادئة",
    "إعلان كوب عصير مانجو طازج مع قطرات ماء منعشة",
    "قصر تراثي مضاء بالفوانيس تحت سماء ليلية مرصعة بالنجوم",
    "شخصية كرتونية لطيفة لرائد فضاء يطفو قرب كوكب زحل",
    "تصميم شعار عصري لمقهى أنيق بإضاءة دافئة"
)

val quickVideoIdeas = listOf(
    "إعلان قصير لمتجر عطور عربية فاخرة",
    "فيديو ملهم عن النجاح وبداية صباح جديدة",
    "قصة قصيرة عن رحلة سياحية إلى البحر الأحمر",
    "إعلان ترويجي لمطعم مأكولات شرقية شهية"
)
