package com.example.domain

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralError
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintTertiary
import com.example.ui.theme.OrangeContainer
import com.example.ui.theme.OrangeWarm
import com.example.ui.theme.PlumContainer
import com.example.ui.theme.PlumViolet
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.SkyCyan

enum class DifficultyLevel(val levelInt: Int, val labelTr: String) {
    EASY(1, "Kolay"),
    MEDIUM(2, "Orta"),
    HARD(3, "Zor");

    companion object {
        fun fromInt(level: Int): DifficultyLevel = when (level) {
            1 -> EASY
            2 -> MEDIUM
            else -> HARD
        }
    }
}

enum class BilsemCategory(
    val id: String,
    val titleTr: String,
    val subtitleTr: String,
    val accentColor: Color,
    val containerColor: Color
) {
    PATTERN(
        id = "pattern",
        titleTr = "Örüntü Tamamlama",
        subtitleTr = "Sıradaki şekli keşfet",
        accentColor = CobaltPrimary,
        containerColor = CobaltContainer
    ),
    MATRIX(
        id = "matrix",
        titleTr = "Matris Mantığı",
        subtitleTr = "Tablodaki eksik parçayı bul",
        accentColor = PlumViolet,
        containerColor = PlumContainer
    ),
    ODD_ONE_OUT(
        id = "odd_one_out",
        titleTr = "Farklı Olanı Bul",
        subtitleTr = "Kurala uymayan şekli seç",
        accentColor = CoralError,
        containerColor = CoralContainer
    ),
    SHADOW(
        id = "shadow",
        titleTr = "Gölge Eşleştirme",
        subtitleTr = "Resmin gerçek gölgesini yakala",
        accentColor = OrangeWarm,
        containerColor = OrangeContainer
    ),
    SYMMETRY(
        id = "symmetry",
        titleTr = "Ayna Simetrisi",
        subtitleTr = "Aynadaki yansımayı bul",
        accentColor = SkyCyan,
        containerColor = SkyContainer
    ),
    MEMORY(
        id = "memory",
        titleTr = "Hafıza Oyunu",
        subtitleTr = "Şekilleri aklında tut",
        accentColor = MintTertiary,
        containerColor = MintContainer
    ),
    PART_WHOLE(
        id = "part_whole",
        titleTr = "Parça - Bütün",
        subtitleTr = "Desendeki eksik köşeyi tamamla",
        accentColor = CobaltPrimary,
        containerColor = CobaltContainer
    ),
    CODING(
        id = "coding",
        titleTr = "Şifre Çözme",
        subtitleTr = "Sembollerin gizli şifresini bul",
        accentColor = PlumViolet,
        containerColor = PlumContainer
    ),
    ROTATION(
        id = "rotation",
        titleTr = "Şekli Döndürme",
        subtitleTr = "Dönüş sonrası şekli hayal et",
        accentColor = SkyCyan,
        containerColor = SkyContainer
    ),
    CUBE_COUNTING(
        id = "cube_counting",
        titleTr = "Küp Sayma",
        subtitleTr = "3 boyutlu küpleri say",
        accentColor = OrangeWarm,
        containerColor = OrangeContainer
    )
}

enum class ShapeKind(val trName: String) {
    CIRCLE("daire"),
    SQUARE("kare"),
    TRIANGLE("üçgen"),
    STAR("yıldız"),
    DIAMOND("baklava"),
    HEXAGON("altıgen"),
    HEART("kalp"),
    ARROW("ok")
}

enum class TileColor(val color: Color, val trName: String) {
    COBALT(CobaltPrimary, "mavi"),
    AMBER(AmberSecondary, "sarı"),
    MINT(MintTertiary, "yeşil"),
    CORAL(CoralError, "kırmızı"),
    VIOLET(PlumViolet, "mor"),
    SKY(SkyCyan, "turkuaz")
}

enum class FillStyle(val trName: String) {
    SOLID("içi dolu"),
    OUTLINE("içi boş")
}

data class ShapeToken(
    val shape: ShapeKind,
    val color: TileColor,
    val rotationDeg: Float = 0f,
    val scaleFactor: Float = 1f,
    val fillStyle: FillStyle = FillStyle.SOLID,
    val innerDots: Int = 0
)

enum class SilhouetteFigure(val trName: String) {
    ROCKET("roket"),
    ROBOT("robot"),
    SAILBOAT("yelkenli"),
    HOUSE("ev"),
    BUTTERFLY("kelebek"),
    FLOWER("çiçek"),
    CAT("kedi"),
    TREE("ağaç"),
    TRAIN("tren"),
    CROWN("taç"),
    FISH("balık"),
    UMBRELLA("şemsiye"),
    AIRPLANE("uçak"),
    CASTLE("kale")
}

sealed interface VisualTile {
    data class SingleShape(val token: ShapeToken) : VisualTile
    data class MultiShape(val tokens: List<ShapeToken>) : VisualTile
    data class PixelPattern(
        val rows: Int,
        val cols: Int,
        val cells: List<TileColor?>
    ) : VisualTile

    data class ShapeGrid(
        val rows: Int,
        val cols: Int,
        val cells: List<ShapeToken?>,
        val highlightIndex: Int = -1
    ) : VisualTile

    data class CompositeSilhouette(
        val figure: SilhouetteFigure,
        val isShadow: Boolean,
        val mirrorX: Boolean = false,
        val missingDetail: Boolean = false,
        val extraDetail: Boolean = false,
        val rotationDeg: Float = 0f
    ) : VisualTile

    data class CubeStack(
        val gridSize: Int,
        val heights: List<Int>,
        val color: TileColor
    ) : VisualTile

    data class NumberBadge(
        val number: Int,
        val color: TileColor
    ) : VisualTile
}

enum class MirrorAxis {
    VERTICAL,
    HORIZONTAL
}

sealed interface PuzzlePromptVisual {
    data class Sequence(val items: List<VisualTile?>) : PuzzlePromptVisual
    data class Matrix(val size: Int, val cells: List<VisualTile?>) : PuzzlePromptVisual
    data object PickOddOne : PuzzlePromptVisual
    data class TargetTile(val tile: VisualTile) : PuzzlePromptVisual
    data class SymmetryPrompt(val source: VisualTile, val axis: MirrorAxis) : PuzzlePromptVisual
    data class MemoryPrompt(
        val studyBoard: VisualTile.ShapeGrid,
        val recallBoard: VisualTile.ShapeGrid?
    ) : PuzzlePromptVisual
    data class PartWholeQuilt(
        val fullRows: Int,
        val fullCols: Int,
        val cells: List<TileColor?>
    ) : PuzzlePromptVisual
    data class VisualCipher(
        val legend: List<Pair<VisualTile, VisualTile>>,
        val promptItems: List<VisualTile>
    ) : PuzzlePromptVisual
    data class RotationPrompt(
        val source: VisualTile,
        val rotationDeg: Int,
        val directionLabel: String
    ) : PuzzlePromptVisual
}

data class BilsemQuestion(
    val id: String,
    val questionNumber: Int = 1,
    val category: BilsemCategory,
    val level: Int,
    val difficulty: DifficultyLevel = DifficultyLevel.fromInt(level),
    val examStyleTag: String? = null,
    val questionText: String,
    val hintText: String,
    val explanationText: String,
    val solutionSteps: List<String> = listOf(explanationText),
    val promptVisual: PuzzlePromptVisual,
    val options: List<VisualTile>,
    val correctOptionIndex: Int,
    val isMemoryPhaseQuestion: Boolean = false
)

data class BadgeInfo(
    val id: String,
    val title: String,
    val description: String,
    val accentColor: Color
)

object BadgeCatalog {
    val all = listOf(
        BadgeInfo("first_step", "İlk Adım", "İlk BİLSEM oyununu tamamladın!", CobaltPrimary),
        BadgeInfo("star_collector_10", "Yıldız Toplayıcı", "Toplam 10 yıldıza ulaştın.", AmberSecondary),
        BadgeInfo("star_master_30", "Süper Yıldız", "Toplam 30 yıldıza ulaştın.", OrangeWarm),
        BadgeInfo("perfect_round", "Tam İsabet", "Bir oyundaki tüm soruları doğru çözdün.", MintTertiary),
        BadgeInfo("streak_3", "Üst Üste Başarı", "3 oyun arka arkaya yüksek puan aldın.", CoralError),
        BadgeInfo("pattern_master", "Örüntü Ustası", "Örüntü Tamamlama oyununda parladın.", CobaltPrimary),
        BadgeInfo("matrix_genius", "Matris Dehası", "Matris Mantığı sorularını çözdün.", PlumViolet),
        BadgeInfo("sharp_eye", "Keskin Göz", "Farklı Olanı Bul oyununda harikaydın.", CoralError),
        BadgeInfo("shadow_detective", "Gölge Dedektifi", "Doğru gölgeleri kolayca yakaladın.", OrangeWarm),
        BadgeInfo("mirror_wizard", "Ayna Büyücüsü", "Simetri yansımalarını ustaca bildin.", SkyCyan),
        BadgeInfo("memory_hero", "Hafıza Kahramanı", "Görsel hafızanla yıldızları topladın.", MintTertiary),
        BadgeInfo("part_whole_master", "Parça Ustası", "Bütün-parça desenlerini başarıyla tamamladın.", CobaltPrimary),
        BadgeInfo("coding_wizard", "Şifre Çözücü", "Görsel şifreleri ustaca çözdün.", PlumViolet),
        BadgeInfo("rotation_master", "Döndürme Ustası", "Şekillerin dönüş yönünü doğru bildin.", SkyCyan),
        BadgeInfo("cube_counter", "Küp Mühendisi", "3 boyutlu küpleri kusursuz saydın.", OrangeWarm),
        BadgeInfo("bilsem_champion", "BİLSEM Şampiyonu", "Karışık Deneme Sınavında yüksek puan aldın!", AmberSecondary)
    )
}
