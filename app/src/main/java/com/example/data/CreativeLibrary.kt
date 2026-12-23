package com.example.data

import androidx.annotation.DrawableRes
import com.example.R

enum class TemplateCategory(val id: String, val labelAr: String) {
    ALL("all", "الكل"),
    ADS("ads", "إعلانات"),
    REELS("reels", "ريلز"),
    QUOTES("quotes", "اقتباسات"),
    CINEMA("cinema", "سينمائي"),
    EDUCATIONAL("edu", "تعليمي")
}

data class LibraryTemplate(
    val id: String,
    val titleAr: String,
    val subtitleAr: String,
    val category: TemplateCategory,
    val promptAr: String,
    val badgeAr: String,
    val style: ArtStyle,
    val ratio: StudioAspectRatio,
    val forVideo: Boolean,
    val forDesigner: Boolean = false,
    val posterThemeId: String = "obsidian_gold",
    val voiceoverHintAr: String = "",
    @DrawableRes val imageRes: Int
)

enum class PosterFrameStyle(val id: String, val labelAr: String) {
    NONE("none", "بدون"),
    SLIM("slim", "إطار رفيع"),
    CORNERS("corners", "زوايا سينمائية")
}

data class PosterTheme(
    val id: String,
    val labelAr: String,
    val startColor: Long,
    val endColor: Long,
    val accentColor: Long,
    val textColor: Long,
    val subtitleColor: Long
)

val posterThemes = listOf(
    PosterTheme(
        id = "obsidian_gold",
        labelAr = "ذهب وأوبسيديان",
        startColor = 0xFF141118,
        endColor = 0xFF2D1E0E,
        accentColor = 0xFFFFB454,
        textColor = 0xFFFFFBF4,
        subtitleColor = 0xFFD9C7AE
    ),
    PosterTheme(
        id = "sunset_cinema",
        labelAr = "غروب سينمائي",
        startColor = 0xFF2B0F1E,
        endColor = 0xFFB44424,
        accentColor = 0xFFFFC166,
        textColor = 0xFFFFFFFF,
        subtitleColor = 0xFFFFE0C7
    ),
    PosterTheme(
        id = "emerald_luxury",
        labelAr = "زمردي فاخر",
        startColor = 0xFF06201D,
        endColor = 0xFF0F4C43,
        accentColor = 0xFF2EE6C5,
        textColor = 0xFFF3FFFC,
        subtitleColor = 0xFFB7E9DE
    ),
    PosterTheme(
        id = "neon_cyber",
        labelAr = "نيون عصري",
        startColor = 0xFF0D0B26,
        endColor = 0xFF3E1049,
        accentColor = 0xFFFF4D8D,
        textColor = 0xFFFFFFFF,
        subtitleColor = 0xFFE5C4F2
    ),
    PosterTheme(
        id = "royal_indigo",
        labelAr = "ملكي نيلي",
        startColor = 0xFF0B1330,
        endColor = 0xFF233A7A,
        accentColor = 0xFF60A5FA,
        textColor = 0xFFF8FAFF,
        subtitleColor = 0xFFC7DAFA
    ),
    PosterTheme(
        id = "warm_desert",
        labelAr = "صحراء دافئة",
        startColor = 0xFF2A1B12,
        endColor = 0xFF6E4326,
        accentColor = 0xFFFFD08A,
        textColor = 0xFFFFFAF2,
        subtitleColor = 0xFFEED5B6
    ),
    PosterTheme(
        id = "ruby_stage",
        labelAr = "ياقوتي مسرحي",
        startColor = 0xFF23080D,
        endColor = 0xFF7A1828,
        accentColor = 0xFFFF7A8A,
        textColor = 0xFFFFFFFF,
        subtitleColor = 0xFFFFCCD3
    ),
    PosterTheme(
        id = "ocean_mist",
        labelAr = "محيط هادئ",
        startColor = 0xFF071A26,
        endColor = 0xFF0E5A73,
        accentColor = 0xFF5CE1E6,
        textColor = 0xFFF4FDFF,
        subtitleColor = 0xFFC2ECF0
    ),
    PosterTheme(
        id = "minimal_slate",
        labelAr = "رمادي أنيق",
        startColor = 0xFF141820,
        endColor = 0xFF283040,
        accentColor = 0xFFE2E8F0,
        textColor = 0xFFFFFFFF,
        subtitleColor = 0xFFCBD5E1
    ),
    PosterTheme(
        id = "minimal_light",
        labelAr = "أبيض حديث",
        startColor = 0xFFF8F9FC,
        endColor = 0xFFE7ECF5,
        accentColor = 0xFFFF7A26,
        textColor = 0xFF111827,
        subtitleColor = 0xFF4B5563
    )
)

val expandedLibraryTemplates = listOf(
    LibraryTemplate(
        id = "perfume_ad",
        titleAr = "إعلان عطر عود فاخر",
        subtitleAr = "دخان ذهبي وإضاءة استوديو",
        category = TemplateCategory.ADS,
        promptAr = "زجاجة عطر عود عربي فاخرة على حجر أسود لامع محاطة بدخان ذهبي دافئ وإضاءة سينمائية راقية",
        badgeAr = "إعلان",
        style = ArtStyle.PRODUCT,
        ratio = StudioAspectRatio.SQUARE,
        forVideo = false,
        forDesigner = true,
        posterThemeId = "obsidian_gold",
        imageRes = R.drawable.img_template_product_1798032372828
    ),
    LibraryTemplate(
        id = "coffee_reel",
        titleAr = "ريلز قهوة مختصة",
        subtitleAr = "قصة قصيرة جاهزة بالتعليق الصوتي",
        category = TemplateCategory.REELS,
        promptAr = "صباحك يبدأ بفنجان قهوة مختصة مع بخار دافئ وأشعة شمس ذهبية",
        badgeAr = "ريلز",
        style = ArtStyle.PHOTO,
        ratio = StudioAspectRatio.REELS,
        forVideo = true,
        voiceoverHintAr = "صباحك يبدأ بمزاج رايق وفنجان قهوة محضّرة بكل شغف.",
        imageRes = R.drawable.img_template_reel_1798032375319
    ),
    LibraryTemplate(
        id = "desert_oasis",
        titleAr = "واحة المستقبل",
        subtitleAr = "مشهد فيلم خيال علمي سينمائي",
        category = TemplateCategory.CINEMA,
        promptAr = "واحة زجاجية مستقبلية مضيئة بالأزرق الفيروزي والعنبر الدافئ وسط كثبان رملية ذهبية تحت النجوم",
        badgeAr = "سينمائي",
        style = ArtStyle.CINEMATIC,
        ratio = StudioAspectRatio.LANDSCAPE,
        forVideo = false,
        forDesigner = true,
        posterThemeId = "emerald_luxury",
        imageRes = R.drawable.img_template_cinema_1798032374723
    ),
    LibraryTemplate(
        id = "quote_success",
        titleAr = "بطاقة اقتباس ملهم",
        subtitleAr = "تصميم مجاني فوري للنشر",
        category = TemplateCategory.QUOTES,
        promptAr = "الخطوة الصغيرة اليوم تصنع فرقاً كبيراً غداً",
        badgeAr = "حكمة اليوم",
        style = ArtStyle.DIGITAL_ART,
        ratio = StudioAspectRatio.SQUARE,
        forVideo = false,
        forDesigner = true,
        posterThemeId = "minimal_light",
        imageRes = R.drawable.img_hero_studio_1798032372900
    ),
    LibraryTemplate(
        id = "sale_banner",
        titleAr = "إعلان خصم وعرض خاص",
        subtitleAr = "بطاقة تسويقية جاهزة مجاناً",
        category = TemplateCategory.ADS,
        promptAr = "خصم خاص يصل إلى 40% لفترة محدودة",
        badgeAr = "عرض حصري",
        style = ArtStyle.PRODUCT,
        ratio = StudioAspectRatio.SQUARE,
        forVideo = false,
        forDesigner = true,
        posterThemeId = "ruby_stage",
        imageRes = R.drawable.img_template_product_1798032372828
    ),
    LibraryTemplate(
        id = "motivation_reel",
        titleAr = "فيديو تحفيزي قصير",
        subtitleAr = "مثالي لتيك توك وريلز",
        category = TemplateCategory.REELS,
        promptAr = "فيديو ملهم عن الإصرار وبناء العادات اليومية وتحقيق الأهداف خطوة بخطوة",
        badgeAr = "فيديو صوتي",
        style = ArtStyle.CINEMATIC,
        ratio = StudioAspectRatio.REELS,
        forVideo = true,
        voiceoverHintAr = "لا تنتظر الظروف المثالية، ابدأ اليوم ولو بخطوة واحدة ثابتة.",
        imageRes = R.drawable.img_template_cinema_1798032374723
    ),
    LibraryTemplate(
        id = "edu_tip_card",
        titleAr = "معلومة سريعة في تصميم",
        subtitleAr = "منشور تعليمي أنيق ومرتب",
        category = TemplateCategory.EDUCATIONAL,
        promptAr = "3 أسرار لزيادة تفاعل متابعيك خلال أسبوع واحد",
        badgeAr = "تعلم في دقيقة",
        style = ArtStyle.DIGITAL_ART,
        ratio = StudioAspectRatio.PORTRAIT,
        forVideo = false,
        forDesigner = true,
        posterThemeId = "royal_indigo",
        imageRes = R.drawable.img_hero_studio_1798032372900
    ),
    LibraryTemplate(
        id = "restaurant_reel",
        titleAr = "ريلز مطعم ومأكولات",
        subtitleAr = "إعلان شهي جاهز للصوت",
        category = TemplateCategory.ADS,
        promptAr = "إعلان قصير لمطعم مأكولات شرقية فاخرة مع لقطات قريبة دافئة وإضاءة شهية",
        badgeAr = "إعلان فيديو",
        style = ArtStyle.PHOTO,
        ratio = StudioAspectRatio.REELS,
        forVideo = true,
        voiceoverHintAr = "النكهة الأصيلة التي لا تُنسى، محضّرة طازجة لك كل يوم.",
        imageRes = R.drawable.img_template_reel_1798032375319
    ),
    LibraryTemplate(
        id = "quote_patience",
        titleAr = "اقتباس عن الطموح",
        subtitleAr = "خلفية غروب دافئة",
        category = TemplateCategory.QUOTES,
        promptAr = "كل حلم كبير بدأ بفكرة آمن بها صاحبها",
        badgeAr = "إلهام",
        style = ArtStyle.CINEMATIC,
        ratio = StudioAspectRatio.PORTRAIT,
        forVideo = false,
        forDesigner = true,
        posterThemeId = "sunset_cinema",
        imageRes = R.drawable.img_template_cinema_1798032374723
    ),
    LibraryTemplate(
        id = "travel_story",
        titleAr = "قصة سفر ومغامرة",
        subtitleAr = "فيديو ذكريات من صورك",
        category = TemplateCategory.CINEMA,
        promptAr = "فيديو سينمائي عن رحلة ساحلية ساحرة وقت الغروب مع أمواج هادئة",
        badgeAr = "سفر",
        style = ArtStyle.CINEMATIC,
        ratio = StudioAspectRatio.LANDSCAPE,
        forVideo = true,
        voiceoverHintAr = "بعض الرحلات لا تغيّر المكان فقط، بل تغيّر نظرتنا للحياة.",
        imageRes = R.drawable.img_template_cinema_1798032374723
    ),
    LibraryTemplate(
        id = "tech_launch",
        titleAr = "إطلاق منتج تقني",
        subtitleAr = "تصميم نيون مستقبلي",
        category = TemplateCategory.ADS,
        promptAr = "الجيل الجديد وصل الآن بتجربة أسرع وأذكى",
        badgeAr = "جديد",
        style = ArtStyle.NEON,
        ratio = StudioAspectRatio.SQUARE,
        forVideo = false,
        forDesigner = true,
        posterThemeId = "neon_cyber",
        imageRes = R.drawable.img_hero_studio_1798032372900
    ),
    LibraryTemplate(
        id = "edu_video",
        titleAr = "شرح تعليمي مصوّر",
        subtitleAr = "مناسب ليوتيوب وستوري",
        category = TemplateCategory.EDUCATIONAL,
        promptAr = "فيديو تعليمي مبسط يشرح 3 نصائح لإدارة الوقت وزيادة الإنتاجية اليومية",
        badgeAr = "تعليمي",
        style = ArtStyle.DIGITAL_ART,
        ratio = StudioAspectRatio.REELS,
        forVideo = true,
        voiceoverHintAr = "قسّم يومك إلى مهام قصيرة وركّز على الأهم أولاً.",
        imageRes = R.drawable.img_template_reel_1798032375319
    )
)

val arabicQuotePresets = listOf(
    "النجاح عادة يومية، وليس لحظة عابرة." to "ابدأ الآن ولو بخطوة صغيرة",
    "الخطوة الأولى هي نصف الطريق دائماً." to "حكمة اليوم • ستوديو إبداع",
    "الجودة الحقيقية تتحدث عن نفسها." to "عرض خاص لفترة محدودة",
    "كل فكرة عظيمة بدأت ببساطة." to "إلهام وإبداع بلا حدود",
    "استثمر في وقتك، فهو أغلى ما تملك." to "تطوير الذات والإنتاجية",
    "صباح جديد يحمل فرصاً جديدة." to "بداية ملهمة ليومك",
    "خصم خاص 40% على جميع المنتجات." to "اطلب الآن قبل نفاد الكمية",
    "كن أنت التغيير الذي تريد رؤيته." to "اقتباس ملهم"
)

val designerBadges = listOf(
    "عرض خاص",
    "جديد",
    "حكمة اليوم",
    "تعلم في دقيقة",
    "إلهام",
    "خصم 40%",
    "حصري",
    "قصة قصيرة"
)

val expandedQuickImageIdeas = listOf(
    "غروب ذهبي فوق النيل مع مراكب شراعية هادئة",
    "إعلان كوب عصير مانجو طازج مع قطرات ماء منعشة",
    "قصر تراثي مضاء بالفوانيس تحت سماء مرصعة بالنجوم",
    "رائد فضاء لطيف يطفو قرب كوكب زحل بألوان سينمائية",
    "تصميم شعار عصري لمقهى أنيق بإضاءة دافئة",
    "زجاجة عطر فاخر وسط بتلات الورد والدخان الذهبي",
    "منظر بانورامي لجبال ضبابية وقت الشروق",
    "سماعات لاسلكية فاخرة بإضاءة نيون زرقاء",
    "طبق قهوة وحلويات شرقية بتصوير استوديو احترافي",
    "سيارة رياضية كلاسيكية على طريق ساحلي وقت الغروب"
)

val expandedQuickVideoIdeas = listOf(
    "إعلان قصير لمتجر عطور عربية فاخرة",
    "فيديو ملهم عن النجاح وبداية صباح جديدة",
    "قصة قصيرة عن رحلة سياحية إلى البحر الأحمر",
    "إعلان ترويجي لمطعم مأكولات شرقية شهية",
    "3 نصائح سريعة لتطوير مشروعك الصغير",
    "إطلاق مجموعة أزياء صيفية أنيقة",
    "ريلز تحفيزي عن الرياضة والنشاط اليومي",
    "فيديو تعريف بتطبيق أو متجر إلكتروني جديد"
)
