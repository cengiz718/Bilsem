package com.example.domain

import kotlin.random.Random

object PuzzleGenerator {

    const val QUESTIONS_PER_CATEGORY_PER_DIFFICULTY = 4_000
    const val QUESTIONS_PER_CATEGORY = QUESTIONS_PER_CATEGORY_PER_DIFFICULTY * 3 // 12,000
    const val TOTAL_QUESTION_BANK_SIZE = QUESTIONS_PER_CATEGORY * 10 // 120,000

    private val basicShapes = listOf(
        ShapeKind.CIRCLE,
        ShapeKind.SQUARE,
        ShapeKind.TRIANGLE,
        ShapeKind.STAR,
        ShapeKind.DIAMOND,
        ShapeKind.HEXAGON,
        ShapeKind.HEART
    )

    private val asymmetricFigures = listOf(
        SilhouetteFigure.ROCKET,
        SilhouetteFigure.SAILBOAT,
        SilhouetteFigure.TRAIN,
        SilhouetteFigure.FISH,
        SilhouetteFigure.AIRPLANE,
        SilhouetteFigure.CASTLE,
        SilhouetteFigure.CAT,
        SilhouetteFigure.UMBRELLA
    )

    private val allColors = TileColor.entries
    private val optionLabels = listOf("A", "B", "C", "D")
    private val pastExamYears = listOf(
        "2018 BİLSEM Tarzı",
        "2019 BİLSEM Tarzı",
        "2021 BİLSEM Tarzı",
        "2022 BİLSEM Tarzı",
        "2023 BİLSEM Tarzı",
        "2024 BİLSEM Tarzı",
        "2025 BİLSEM Tarzı"
    )

    fun generateQuestionAt(globalIndex: Int): BilsemQuestion {
        val safeIdx = ((globalIndex % TOTAL_QUESTION_BANK_SIZE) + TOTAL_QUESTION_BANK_SIZE) % TOTAL_QUESTION_BANK_SIZE
        val categories = BilsemCategory.entries
        val catIdx = safeIdx / QUESTIONS_PER_CATEGORY
        val withinCat = safeIdx % QUESTIONS_PER_CATEGORY
        val diffIdx = withinCat / QUESTIONS_PER_CATEGORY_PER_DIFFICULTY
        val variantId = withinCat % QUESTIONS_PER_CATEGORY_PER_DIFFICULTY

        val category = categories[catIdx]
        val level = diffIdx + 1
        val isPastExamArchetype = (variantId % 8 == 0)
        val examTag = if (isPastExamArchetype) {
            pastExamYears[(safeIdx / 8) % pastExamYears.size]
        } else {
            null
        }

        val mixedSeed = mix64(safeIdx.toLong() + -0x61C8864680B583EBL)
        val rng = Random(mixedSeed)
        val raw = generateSingle(category, level, variantId, rng)

        return raw.copy(
            id = "q_${safeIdx + 1}",
            questionNumber = safeIdx + 1,
            difficulty = DifficultyLevel.fromInt(level),
            examStyleTag = examTag
        )
    }

    fun generateCategorySession(
        category: BilsemCategory,
        level: Int,
        count: Int = 15,
        seed: Long = System.currentTimeMillis()
    ): List<BilsemQuestion> {
        val rng = Random(seed)
        val catOffset = category.ordinal * QUESTIONS_PER_CATEGORY
        val diffOffset = (level.coerceIn(1, 3) - 1) * QUESTIONS_PER_CATEGORY_PER_DIFFICULTY
        val seenSignatures = HashSet<String>()
        val results = mutableListOf<BilsemQuestion>()
        var attempt = 0
        while (results.size < count && attempt < count * 6) {
            val variantId = rng.nextInt(QUESTIONS_PER_CATEGORY_PER_DIFFICULTY)
            val q = generateQuestionAt(catOffset + diffOffset + variantId)
            val sig = "${q.promptVisual}|${q.options[q.correctOptionIndex]}"
            if (seenSignatures.add(sig) || attempt >= count * 4) {
                results.add(q)
            }
            attempt++
        }
        return results
    }

    fun generateMixedExam(
        difficultyFilter: DifficultyLevel? = null,
        pastExamOnly: Boolean = false,
        count: Int = 20,
        seed: Long = System.currentTimeMillis()
    ): List<BilsemQuestion> = generateExamByStage(
        stage = BilsemExamStage.ALL_AREAS,
        difficultyFilter = difficultyFilter,
        pastExamOnly = pastExamOnly,
        count = count,
        seed = seed
    )

    fun generateExamByStage(
        stage: BilsemExamStage,
        difficultyFilter: DifficultyLevel? = null,
        pastExamOnly: Boolean = false,
        count: Int = 20,
        seed: Long = System.currentTimeMillis()
    ): List<BilsemQuestion> {
        val rng = Random(seed)
        val categories = BilsemCategory.entries.filter { it.belongsToStage(stage) }
            .ifEmpty { BilsemCategory.entries }
        val seenSignatures = HashSet<String>()
        val results = mutableListOf<BilsemQuestion>()
        var attempt = 0
        while (results.size < count && attempt < count * 6) {
            val cat = categories[results.size % categories.size]
            val level = difficultyFilter?.levelInt ?: run {
                val frac = results.size.toFloat() / count.coerceAtLeast(1)
                when {
                    frac < 0.34f -> 1
                    frac < 0.70f -> 2
                    else -> 3
                }
            }
            val rawVariant = rng.nextInt(QUESTIONS_PER_CATEGORY_PER_DIFFICULTY)
            val variantId = if (pastExamOnly) (rawVariant / 8) * 8 else rawVariant
            val globalIdx = cat.ordinal * QUESTIONS_PER_CATEGORY +
                (level - 1) * QUESTIONS_PER_CATEGORY_PER_DIFFICULTY +
                variantId
            val q = generateQuestionAt(globalIdx)
            val sig = "${q.promptVisual}|${q.options[q.correctOptionIndex]}"
            if (seenSignatures.add(sig) || attempt >= count * 4) {
                results.add(q)
            }
            attempt++
        }
        return results
    }

    fun getStudyBankPage(
        category: BilsemCategory?,
        difficulty: DifficultyLevel?,
        pastExamOnly: Boolean,
        pageIndex: Int,
        pageSize: Int = 20
    ): Pair<List<BilsemQuestion>, Int> {
        val matchingCats = if (category != null) listOf(category) else BilsemCategory.entries
        val matchingDiffs = if (difficulty != null) listOf(difficulty.levelInt) else listOf(1, 2, 3)
        val variantsPerSlot = if (pastExamOnly) QUESTIONS_PER_CATEGORY_PER_DIFFICULTY / 8 else QUESTIONS_PER_CATEGORY_PER_DIFFICULTY
        val totalCount = matchingCats.size * matchingDiffs.size * variantsPerSlot
        if (totalCount == 0) return emptyList<BilsemQuestion>() to 0

        val startRank = (pageIndex.coerceAtLeast(0) * pageSize).coerceAtMost(totalCount)
        val endRank = (startRank + pageSize).coerceAtMost(totalCount)
        val perDiffBlock = matchingDiffs.size * variantsPerSlot

        val items = (startRank until endRank).map { rank ->
            val catSlot = rank / perDiffBlock
            val rem = rank % perDiffBlock
            val diffSlot = rem / variantsPerSlot
            val varSlot = rem % variantsPerSlot

            val cat = matchingCats[catSlot]
            val level = matchingDiffs[diffSlot]
            val variantId = if (pastExamOnly) varSlot * 8 else varSlot
            val globalIdx = cat.ordinal * QUESTIONS_PER_CATEGORY +
                (level - 1) * QUESTIONS_PER_CATEGORY_PER_DIFFICULTY +
                variantId

            // In study bank, show memory board directly (isMemoryPhaseQuestion = false)
            generateQuestionAt(globalIdx).copy(isMemoryPhaseQuestion = false)
        }
        return items to totalCount
    }

    private fun mix64(zInput: Long): Long {
        var z = zInput
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        return z xor (z ushr 31)
    }

    private fun generateSingle(
        category: BilsemCategory,
        level: Int,
        idx: Int,
        rng: Random
    ): BilsemQuestion = when (category) {
        BilsemCategory.PATTERN -> generatePatternQuestion(level, idx, rng)
        BilsemCategory.MATRIX -> generateMatrixQuestion(level, idx, rng)
        BilsemCategory.ODD_ONE_OUT -> generateOddOneOutQuestion(level, idx, rng)
        BilsemCategory.SHADOW -> generateShadowQuestion(level, idx, rng)
        BilsemCategory.SYMMETRY -> generateSymmetryQuestion(level, idx, rng)
        BilsemCategory.MEMORY -> generateMemoryQuestion(level, idx, rng)
        BilsemCategory.PART_WHOLE -> generatePartWholeQuestion(level, idx, rng)
        BilsemCategory.CODING -> generateCodingQuestion(level, idx, rng)
        BilsemCategory.ROTATION -> generateRotationQuestion(level, idx, rng)
        BilsemCategory.CUBE_COUNTING -> generateCubeCountingQuestion(level, idx, rng)
    }

    private fun tokenDesc(t: ShapeToken): String {
        val dotPart = if (t.innerDots > 0) " (${t.innerDots} noktalı)" else ""
        val fillPart = if (t.fillStyle == FillStyle.OUTLINE) "içi boş " else ""
        return "$fillPart${t.color.trName} ${t.shape.trName}$dotPart"
    }

    private fun generatePatternQuestion(level: Int, idx: Int, rng: Random): BilsemQuestion {
        val shapes = basicShapes.shuffled(rng)
        val colors = allColors.shuffled(rng)

        val sequence: List<ShapeToken>
        val missingIndex: Int
        val answer: ShapeToken
        val distractors = mutableListOf<ShapeToken>()
        val hint: String
        val step1: String
        val step2: String

        when {
            level == 1 -> {
                val a = ShapeToken(shapes[0], colors[0])
                val b = ShapeToken(shapes[1], colors[1])
                when (idx % 3) {
                    0 -> {
                        sequence = listOf(a, b, a, b, a, b)
                        missingIndex = 5
                        answer = b
                        hint = "Şekiller bir o, bir bu şeklinde sırayla tekrar ediyor."
                        step1 = "1. Adım: Sıra '${tokenDesc(a)}' ve '${tokenDesc(b)}' olarak birer birer değişiyor."
                        step2 = "2. Adım: '${tokenDesc(a)}' şeklinden hemen sonra '${tokenDesc(b)}' gelmelidir."
                        distractors.addAll(listOf(a, ShapeToken(shapes[2], colors[0]), ShapeToken(b.shape, colors[2])))
                    }
                    1 -> {
                        sequence = listOf(a, a, b, b, a, a)
                        missingIndex = 5
                        answer = a
                        hint = "Her şekil ikişer kez yan yana geliyor!"
                        step1 = "1. Adım: İki '${tokenDesc(a)}' ardından iki '${tokenDesc(b)}' geliyor."
                        step2 = "2. Adım: Sonda tek bir '${tokenDesc(a)}' olduğu için çifti tamamlamak üzere bir '${tokenDesc(a)}' daha gelmelidir."
                        distractors.addAll(listOf(b, ShapeToken(shapes[2], colors[1]), ShapeToken(a.shape, colors[2])))
                    }
                    else -> {
                        val s = shapes[0]
                        val c = colors[0]
                        sequence = listOf(1, 2, 3, 1, 2, 3).map { d -> ShapeToken(s, c, innerDots = d) }
                        missingIndex = 5
                        answer = sequence[5]
                        hint = "Şekiller aynı ama içindeki noktaları say!"
                        step1 = "1. Adım: İçerideki nokta sayısı 1 - 2 - 3 şeklinde artıp başa dönüyor."
                        step2 = "2. Adım: 1 ve 2 noktalı ${s.trName} sonrası 3 noktalı ${c.trName} ${s.trName} gelmelidir."
                        distractors.addAll(listOf(sequence[0], sequence[1], ShapeToken(shapes[1], c, innerDots = 3)))
                    }
                }
            }

            level == 2 -> {
                when (idx % 3) {
                    0 -> {
                        val arrowColor = colors[0]
                        val startRot = listOf(0f, 90f, 180f, 270f).random(rng)
                        sequence = (0 until 6).map { k ->
                            ShapeToken(ShapeKind.ARROW, arrowColor, rotationDeg = (startRot + k * 90f) % 360f)
                        }
                        missingIndex = 5
                        answer = sequence[5]
                        distractors.add(ShapeToken(ShapeKind.ARROW, arrowColor, rotationDeg = (answer.rotationDeg + 90f) % 360f))
                        distractors.add(ShapeToken(ShapeKind.ARROW, arrowColor, rotationDeg = (answer.rotationDeg + 180f) % 360f))
                        distractors.add(ShapeToken(ShapeKind.ARROW, colors[1], rotationDeg = answer.rotationDeg))
                        hint = "Ok her adımda saat yönünde çeyrek tur dönüyor!"
                        step1 = "1. Adım: Okun rengi hep ${arrowColor.trName}, yönü ise her kutuda saat yönünde 90° dönüyor."
                        step2 = "2. Adım: Bir önceki okun saat yönünde bir sonraki konumu doğru cevabı verir."
                    }
                    1 -> {
                        val a = ShapeToken(shapes[0], colors[0])
                        val b = ShapeToken(shapes[1], colors[1])
                        val c = ShapeToken(shapes[2], colors[2])
                        sequence = listOf(a, b, c, a, b, c)
                        missingIndex = 5
                        answer = c
                        distractors.addAll(listOf(a, b, ShapeToken(c.shape, colors[0])))
                        hint = "Üçlü şekil grubu baştan sona aynı sırayla tekrarlanıyor."
                        step1 = "1. Adım: Örüntü '${tokenDesc(a)} → ${tokenDesc(b)} → ${tokenDesc(c)}' üçlüsünden oluşuyor."
                        step2 = "2. Adım: İkinci grupta '${tokenDesc(b)}' sonrasında sıradaki '${tokenDesc(c)}' gelir."
                    }
                    else -> {
                        val s0 = shapes[0]
                        val s1 = shapes[1]
                        val c0 = colors[0]
                        sequence = listOf(
                            ShapeToken(s0, c0, fillStyle = FillStyle.SOLID),
                            ShapeToken(s1, c0, fillStyle = FillStyle.OUTLINE),
                            ShapeToken(s0, c0, fillStyle = FillStyle.SOLID),
                            ShapeToken(s1, c0, fillStyle = FillStyle.OUTLINE),
                            ShapeToken(s0, c0, fillStyle = FillStyle.SOLID),
                            ShapeToken(s1, c0, fillStyle = FillStyle.OUTLINE)
                        )
                        missingIndex = 5
                        answer = sequence[5]
                        distractors.add(ShapeToken(s1, c0, fillStyle = FillStyle.SOLID))
                        distractors.add(ShapeToken(s0, c0, fillStyle = FillStyle.OUTLINE))
                        distractors.add(ShapeToken(s1, colors[1], fillStyle = FillStyle.OUTLINE))
                        hint = "Şekillerin içinin dolu mu boş mu olduğuna dikkat et!"
                        step1 = "1. Adım: İçi dolu ${s0.trName} ile içi boş ${s1.trName} sırayla yer değiştiriyor."
                        step2 = "2. Adım: İçi dolu ${s0.trName} sonrası içi boş ${c0.trName} ${s1.trName} gelmelidir."
                    }
                }
            }

            else -> {
                val s0 = shapes[0]
                val s1 = shapes[1]
                val s2 = shapes[2]
                val c0 = colors[0]
                val c1 = colors[1]
                sequence = listOf(
                    ShapeToken(s0, c0, innerDots = 1),
                    ShapeToken(s1, c1, innerDots = 2),
                    ShapeToken(s2, c0, innerDots = 3),
                    ShapeToken(s0, c1, innerDots = 1),
                    ShapeToken(s1, c0, innerDots = 2),
                    ShapeToken(s2, c1, innerDots = 3)
                )
                missingIndex = if (idx % 2 == 0) 5 else 4
                answer = sequence[missingIndex]
                distractors.add(answer.copy(color = if (answer.color == c0) c1 else c0))
                distractors.add(answer.copy(innerDots = if (answer.innerDots == 3) 1 else answer.innerDots + 1))
                distractors.add(ShapeToken(shapes[3], answer.color, innerDots = answer.innerDots))
                hint = "Hem şekle, hem renge hem de içindeki nokta sayısına ayrı ayrı bak!"
                step1 = "1. Adım: Şekiller 3'lü (${s0.trName}-${s1.trName}-${s2.trName}), noktalar 1-2-3 sırasıyla gidiyor."
                step2 = "2. Adım: Renkler ise ${c0.trName} ve ${c1.trName} olarak her adımda değişiyor; bu yüzden ${tokenDesc(answer)} gelir."
            }
        }

        val promptItems = sequence.mapIndexed { i, tok ->
            if (i == missingIndex) null else VisualTile.SingleShape(tok)
        }
        val (options, correctIdx) = buildUniqueOptions(
            correct = VisualTile.SingleShape(answer),
            candidates = distractors.map { VisualTile.SingleShape(it) },
            rng = rng
        )
        val resultLine = "Sonuç: Doğru cevap ${optionLabels[correctIdx]} şıkkındaki ${tokenDesc(answer)} olur."

        return BilsemQuestion(
            id = "pat_${level}_$idx",
            category = BilsemCategory.PATTERN,
            level = level,
            questionText = "Soru işareti yerine hangi şekil gelmeli?",
            hintText = hint,
            explanationText = "$step1 $step2",
            solutionSteps = listOf(step1, step2, resultLine),
            promptVisual = PuzzlePromptVisual.Sequence(promptItems),
            options = options,
            correctOptionIndex = correctIdx
        )
    }

    private fun generateMatrixQuestion(level: Int, idx: Int, rng: Random): BilsemQuestion {
        val shapes = basicShapes.shuffled(rng)
        val colors = allColors.shuffled(rng)

        if (level <= 2) {
            val s0 = shapes[0]
            val s1 = shapes[1]
            val c0 = colors[0]
            val c1 = colors[1]
            val useFillRule = level == 2 && idx % 2 == 1
            val useDotRule = level == 2 && idx % 2 == 0

            val topLeft = ShapeToken(s0, c0, innerDots = if (useDotRule) 1 else 0, fillStyle = FillStyle.SOLID)
            val topRight = ShapeToken(s0, c1, innerDots = if (useDotRule) 1 else 0, fillStyle = FillStyle.SOLID)
            val bottomLeft = ShapeToken(
                s1, c0,
                innerDots = if (useDotRule) 2 else 0,
                fillStyle = if (useFillRule) FillStyle.OUTLINE else FillStyle.SOLID
            )
            val answer = ShapeToken(
                s1, c1,
                innerDots = if (useDotRule) 2 else 0,
                fillStyle = if (useFillRule) FillStyle.OUTLINE else FillStyle.SOLID
            )

            val distractors = listOf(
                answer.copy(shape = s0),
                answer.copy(color = c0),
                answer.copy(color = colors[2]),
                if (useFillRule) answer.copy(fillStyle = FillStyle.SOLID) else answer.copy(innerDots = if (useDotRule) 1 else 2)
            ).distinct().filter { it != answer }

            val (options, correctIdx) = buildUniqueOptions(
                correct = VisualTile.SingleShape(answer),
                candidates = distractors.map { VisualTile.SingleShape(it) },
                rng = rng
            )

            val step1 = "1. Adım (Satır Kuralı): Üst satırda ${s0.trName}, alt satırda ise ${s1.trName} şekli kullanılıyor."
            val step2 = when {
                useFillRule -> "2. Adım (Sütun & Dolgu): Sağ sütunun rengi ${c1.trName}, alt satırdaki şeklin içi ise boştur."
                useDotRule -> "2. Adım (Sütun & Nokta): Sağ sütun ${c1.trName} renkli, alt satır ise 2 noktalıdır."
                else -> "2. Adım (Sütun Kuralı): Sol sütun ${c0.trName}, sağ sütun ise ${c1.trName} renklidir."
            }
            val resultLine = "Sonuç: İki kuralı birleştirdiğimizde ${optionLabels[correctIdx]} şıkkındaki ${tokenDesc(answer)} elde edilir."

            return BilsemQuestion(
                id = "mat_${level}_$idx",
                category = BilsemCategory.MATRIX,
                level = level,
                questionText = "Tablodaki eksik parçayı bul!",
                hintText = "Satırlardaki şekillere ve sütunlardaki renklere ayrı ayrı bak!",
                explanationText = "$step1 $step2",
                solutionSteps = listOf(step1, step2, resultLine),
                promptVisual = PuzzlePromptVisual.Matrix(
                    size = 2,
                    cells = listOf(
                        VisualTile.SingleShape(topLeft),
                        VisualTile.SingleShape(topRight),
                        VisualTile.SingleShape(bottomLeft),
                        null
                    )
                ),
                options = options,
                correctOptionIndex = correctIdx
            )
        } else {
            val s = listOf(shapes[0], shapes[1], shapes[2])
            val c = listOf(colors[0], colors[1], colors[2])
            val useDots = idx % 2 == 1
            val cells = mutableListOf<VisualTile?>()
            lateinit var answer: ShapeToken
            for (r in 0 until 3) {
                for (col in 0 until 3) {
                    val tok = ShapeToken(
                        shape = s[(r + col) % 3],
                        color = c[(r + 2 * col) % 3],
                        innerDots = if (useDots) (col + 1) else 0
                    )
                    if (r == 2 && col == 2) {
                        answer = tok
                        cells.add(null)
                    } else {
                        cells.add(VisualTile.SingleShape(tok))
                    }
                }
            }
            val distractors = listOf(
                answer.copy(shape = s[0]),
                answer.copy(color = c[0]),
                answer.copy(color = c[1]),
                if (useDots) answer.copy(innerDots = 1) else ShapeToken(s[2], c[2])
            ).distinct().filter { it != answer }

            val (options, correctIdx) = buildUniqueOptions(
                correct = VisualTile.SingleShape(answer),
                candidates = distractors.map { VisualTile.SingleShape(it) },
                rng = rng
            )

            val step1 = "1. Adım: 3x3 matrisin her satırında 3 farklı şekil (${s[0].trName}, ${s[1].trName}, ${s[2].trName}) birer kez bulunur."
            val step2 = "2. Adım: Alt satırda eksik olan şekil ${answer.shape.trName}, eksik olan renk ise ${answer.color.trName} rengidir."
            val resultLine = "Sonuç: Eksik kutuya ${optionLabels[correctIdx]} şıkkındaki ${tokenDesc(answer)} gelmelidir."

            return BilsemQuestion(
                id = "mat_${level}_$idx",
                category = BilsemCategory.MATRIX,
                level = level,
                questionText = "3x3 tablodaki eksik şekil hangisi?",
                hintText = "Her satırda ve sütunda 3 farklı şekil ve 3 farklı renk birer kez yer alıyor.",
                explanationText = "$step1 $step2",
                solutionSteps = listOf(step1, step2, resultLine),
                promptVisual = PuzzlePromptVisual.Matrix(size = 3, cells = cells),
                options = options,
                correctOptionIndex = correctIdx
            )
        }
    }

    private fun generateOddOneOutQuestion(level: Int, idx: Int, rng: Random): BilsemQuestion {
        val shapes = basicShapes.shuffled(rng)
        val colors = allColors.shuffled(rng)

        val normalTiles: List<VisualTile>
        val oddTile: VisualTile
        val hint: String
        val step1: String
        val step2: String

        when {
            level == 1 -> {
                val commonShape = shapes[0]
                val diffShape = shapes[1]
                normalTiles = listOf(
                    VisualTile.SingleShape(ShapeToken(commonShape, colors[0])),
                    VisualTile.SingleShape(ShapeToken(commonShape, colors[1])),
                    VisualTile.SingleShape(ShapeToken(commonShape, colors[2]))
                )
                oddTile = VisualTile.SingleShape(ShapeToken(diffShape, colors[3]))
                hint = "Renkler farklı olabilir ama şekillerin türüne bak!"
                step1 = "1. Adım: Kartların üçünde renkleri farklı olsa da aynı '${commonShape.trName}' şekli var."
                step2 = "2. Adım: Sadece bir kartta farklı olarak '${diffShape.trName}' bulunuyor."
            }

            level == 2 && idx % 2 == 0 -> {
                val baseRot = listOf(0f, 90f, 180f, 270f).random(rng)
                normalTiles = listOf(
                    VisualTile.SingleShape(ShapeToken(ShapeKind.ARROW, colors[0], rotationDeg = baseRot)),
                    VisualTile.SingleShape(ShapeToken(ShapeKind.ARROW, colors[1], rotationDeg = baseRot)),
                    VisualTile.SingleShape(ShapeToken(ShapeKind.ARROW, colors[2], rotationDeg = baseRot))
                )
                oddTile = VisualTile.SingleShape(
                    ShapeToken(ShapeKind.ARROW, colors[3], rotationDeg = (baseRot + 180f) % 360f)
                )
                hint = "Okların hangi yöne baktığına dikkat et!"
                step1 = "1. Adım: Üç karttaki oklar renkleri farklı olsa da aynı yöne bakıyor."
                step2 = "2. Adım: Farklı olan ok ise tam ters yöne bakıyor."
            }

            level == 2 -> {
                normalTiles = listOf(
                    VisualTile.SingleShape(ShapeToken(shapes[0], colors[0], fillStyle = FillStyle.SOLID)),
                    VisualTile.SingleShape(ShapeToken(shapes[1], colors[1], fillStyle = FillStyle.SOLID)),
                    VisualTile.SingleShape(ShapeToken(shapes[2], colors[2], fillStyle = FillStyle.SOLID))
                )
                oddTile = VisualTile.SingleShape(ShapeToken(shapes[3], colors[3], fillStyle = FillStyle.OUTLINE))
                hint = "Şekillerin içi dolu mu yoksa boş mu?"
                step1 = "1. Adım: Üç şeklin içi tamamen boyalı (içi dolu)."
                step2 = "2. Adım: Sadece bir şeklin içi boş olduğu için kuralı bozuyor."
            }

            idx % 2 == 0 -> {
                val targetDots = (idx % 2) + 1
                val oddDots = targetDots + 1
                normalTiles = listOf(
                    VisualTile.SingleShape(ShapeToken(shapes[0], colors[0], innerDots = targetDots)),
                    VisualTile.SingleShape(ShapeToken(shapes[1], colors[1], innerDots = targetDots)),
                    VisualTile.SingleShape(ShapeToken(shapes[2], colors[2], innerDots = targetDots))
                )
                oddTile = VisualTile.SingleShape(ShapeToken(shapes[3], colors[3], innerDots = oddDots))
                hint = "Şekillerin içindeki küçük noktaları say!"
                step1 = "1. Adım: Üç şeklin içinde tam $targetDots adet beyaz nokta bulunuyor."
                step2 = "2. Adım: Farklı olan şeklin içinde ise $oddDots nokta var."
            }

            else -> {
                normalTiles = listOf(
                    VisualTile.MultiShape(listOf(ShapeToken(shapes[0], colors[0]), ShapeToken(shapes[1], colors[1]))),
                    VisualTile.MultiShape(listOf(ShapeToken(shapes[2], colors[1]), ShapeToken(shapes[3], colors[2]))),
                    VisualTile.MultiShape(listOf(ShapeToken(shapes[4], colors[2]), ShapeToken(shapes[0], colors[3])))
                )
                oddTile = VisualTile.MultiShape(
                    listOf(
                        ShapeToken(shapes[1], colors[0]),
                        ShapeToken(shapes[2], colors[3]),
                        ShapeToken(shapes[3], colors[4])
                    )
                )
                hint = "Her kartta kaç tane şekil olduğunu say!"
                step1 = "1. Adım: Kartların üçünde 2'şer adet şekil yer alıyor."
                step2 = "2. Adım: Sadece bir kartta 3 adet şekil bulunduğu için farklıdır."
            }
        }

        val combined = (normalTiles + oddTile).shuffled(rng)
        val correctIdx = combined.indexOf(oddTile)
        val resultLine = "Sonuç: Kurala uymayan farklı şekil ${optionLabels[correctIdx]} şıkkındadır."

        return BilsemQuestion(
            id = "odd_${level}_$idx",
            category = BilsemCategory.ODD_ONE_OUT,
            level = level,
            questionText = "Diğerlerinden farklı olan şekli bul!",
            hintText = hint,
            explanationText = "$step1 $step2",
            solutionSteps = listOf(step1, step2, resultLine),
            promptVisual = PuzzlePromptVisual.PickOddOne,
            options = combined,
            correctOptionIndex = correctIdx
        )
    }

    private fun generateShadowQuestion(level: Int, idx: Int, rng: Random): BilsemQuestion {
        val figures = SilhouetteFigure.entries.shuffled(rng)
        val targetFigure = figures[0]
        val otherFigure = figures[1]
        val baseMirror = rng.nextBoolean()

        val targetTile = VisualTile.CompositeSilhouette(targetFigure, isShadow = false, mirrorX = baseMirror)
        val correctShadow = VisualTile.CompositeSilhouette(targetFigure, isShadow = true, mirrorX = baseMirror)

        val distractors = when (level) {
            1 -> listOf(
                VisualTile.CompositeSilhouette(targetFigure, isShadow = true, mirrorX = baseMirror, missingDetail = true),
                VisualTile.CompositeSilhouette(otherFigure, isShadow = true, mirrorX = baseMirror),
                VisualTile.CompositeSilhouette(figures[2], isShadow = true)
            )
            2 -> listOf(
                VisualTile.CompositeSilhouette(targetFigure, isShadow = true, mirrorX = baseMirror, missingDetail = true),
                VisualTile.CompositeSilhouette(targetFigure, isShadow = true, mirrorX = baseMirror, extraDetail = true),
                VisualTile.CompositeSilhouette(otherFigure, isShadow = true)
            )
            else -> listOf(
                VisualTile.CompositeSilhouette(targetFigure, isShadow = true, mirrorX = !baseMirror),
                VisualTile.CompositeSilhouette(targetFigure, isShadow = true, mirrorX = baseMirror, missingDetail = true),
                VisualTile.CompositeSilhouette(targetFigure, isShadow = true, mirrorX = baseMirror, extraDetail = true)
            )
        }

        val (options, correctIdx) = buildUniqueOptions(
            correct = correctShadow,
            candidates = distractors,
            rng = rng
        )
        val step1 = "1. Adım: Yukarıdaki ${targetFigure.trName} resminin tüm çıkıntılarına, kanat/kuyruk/baca gibi ayrıntılarına bak."
        val step2 = "2. Adım: Yanlış gölgelerin ya bir parçası eksiktir, ya fazladan parçası vardır ya da yönü ters dönmüştür."
        val resultLine = "Sonuç: Resimle birebir örtüşen gerçek gölge ${optionLabels[correctIdx]} şıkkıdır."

        return BilsemQuestion(
            id = "shd_${level}_$idx",
            category = BilsemCategory.SHADOW,
            level = level,
            questionText = "Bu ${targetFigure.trName} resminin gerçek gölgesi hangisi?",
            hintText = "Kenarlardaki küçük parçalara ve sağ-sol yönüne dikkatlice bak!",
            explanationText = "$step1 $step2",
            solutionSteps = listOf(step1, step2, resultLine),
            promptVisual = PuzzlePromptVisual.TargetTile(targetTile),
            options = options,
            correctOptionIndex = correctIdx
        )
    }

    private fun generateSymmetryQuestion(level: Int, idx: Int, rng: Random): BilsemQuestion {
        val colors = allColors.shuffled(rng)
        val c1 = colors[0]
        val c2 = colors[1]
        val axis = if (level >= 2 && idx % 2 == 1) MirrorAxis.HORIZONTAL else MirrorAxis.VERTICAL

        val rows = if (level == 1) 2 else 3
        val cols = if (level == 1) 2 else 3

        val sourceCells = MutableList<TileColor?>(rows * cols) { null }
        if (rows == 2 && cols == 2) {
            // 4 asymmetric 2x2 combinations
            when (idx % 4) {
                0 -> { sourceCells[0] = c1; sourceCells[2] = c1; sourceCells[3] = c2 }
                1 -> { sourceCells[1] = c1; sourceCells[2] = c2; sourceCells[3] = c1 }
                2 -> { sourceCells[0] = c2; sourceCells[1] = c1; sourceCells[2] = c1 }
                else -> { sourceCells[0] = c1; sourceCells[3] = c2 }
            }
        } else {
            // Varied asymmetric 3x3 patterns
            sourceCells[0] = c1
            sourceCells[3] = c1
            sourceCells[4] = c2
            sourceCells[6] = c1
            if (idx % 2 == 0) sourceCells[7] = c2 else sourceCells[1] = c2
            if (level == 3) sourceCells[2] = c2
        }

        val mirroredCells = MutableList<TileColor?>(rows * cols) { null }
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val targetR = if (axis == MirrorAxis.HORIZONTAL) (rows - 1 - r) else r
                val targetC = if (axis == MirrorAxis.VERTICAL) (cols - 1 - c) else c
                mirroredCells[targetR * cols + targetC] = sourceCells[r * cols + c]
            }
        }

        val wrong1 = sourceCells.toList()
        val wrong2 = mirroredCells.toMutableList().apply {
            val tmp = this[0]
            this[0] = this[lastIndex]
            this[lastIndex] = tmp
        }
        val wrong3 = mirroredCells.mapIndexed { i, col ->
            if (col != null && i % 2 == 0) colors[2] else col
        }

        val sourcePattern = VisualTile.PixelPattern(rows, cols, sourceCells)
        val correctPattern = VisualTile.PixelPattern(rows, cols, mirroredCells)

        val (options, correctIdx) = buildUniqueOptions(
            correct = correctPattern,
            candidates = listOf(
                VisualTile.PixelPattern(rows, cols, wrong1),
                VisualTile.PixelPattern(rows, cols, wrong2),
                VisualTile.PixelPattern(rows, cols, wrong3)
            ),
            rng = rng
        )

        val axisName = if (axis == MirrorAxis.VERTICAL) "dikey aynaya (sağ-sol)" else "yatay aynaya (alt-üst)"
        val step1 = "1. Adım: Deseni $axisName göre katladığını hayal et."
        val step2 = "2. Adım: Aynaya yakın olan ${c1.trName} ve ${c2.trName} kareler yansımada da aynaya yakın kalır."
        val resultLine = "Sonuç: Doğru ayna görüntüsü ${optionLabels[correctIdx]} şıkkındadır."

        return BilsemQuestion(
            id = "sym_${level}_$idx",
            category = BilsemCategory.SYMMETRY,
            level = level,
            questionText = if (axis == MirrorAxis.VERTICAL) {
                "Kesik çizgi bir ayna olsaydı diğer tarafta nasıl görünürdü?"
            } else {
                "Yatay aynadaki yansıması hangisi olurdu?"
            },
            hintText = "Aynaya yakın olan kareler yine aynaya yakın olur, uzak olanlar uzakta kalır!",
            explanationText = "$step1 $step2",
            solutionSteps = listOf(step1, step2, resultLine),
            promptVisual = PuzzlePromptVisual.SymmetryPrompt(sourcePattern, axis),
            options = options,
            correctOptionIndex = correctIdx
        )
    }

    private fun generateMemoryQuestion(level: Int, idx: Int, rng: Random): BilsemQuestion {
        val shapes = basicShapes.shuffled(rng)
        val colors = allColors.shuffled(rng)

        val rows = 2
        val cols = if (level == 1) 2 else 3
        val total = rows * cols

        val tokens = List(total) { i ->
            ShapeToken(shapes[i % shapes.size], colors[i % colors.size])
        }
        val studyBoard = VisualTile.ShapeGrid(rows, cols, tokens)

        val askSingleCell = level >= 2 || idx % 2 == 0

        if (askSingleCell) {
            val targetCellIdx = rng.nextInt(total)
            val answer = tokens[targetCellIdx]
            val recallCells = tokens.mapIndexed { i, tok -> if (i == targetCellIdx) null else tok }
            val recallBoard = VisualTile.ShapeGrid(rows, cols, recallCells, highlightIndex = targetCellIdx)

            val distractors = listOf(
                tokens[(targetCellIdx + 1) % total],
                ShapeToken(answer.shape, colors[(colors.indexOf(answer.color) + 1) % colors.size]),
                ShapeToken(shapes[(shapes.indexOf(answer.shape) + 2) % shapes.size], answer.color),
                tokens[(targetCellIdx + 2) % total]
            ).distinct().filter { it != answer }

            val (options, correctIdx) = buildUniqueOptions(
                correct = VisualTile.SingleShape(answer),
                candidates = distractors.map { VisualTile.SingleShape(it) },
                rng = rng
            )
            val rowNum = (targetCellIdx / cols) + 1
            val colNum = (targetCellIdx % cols) + 1
            val step1 = "1. Adım: İlk tabloda $rowNum. satır $colNum. sütundaki kutuda ${tokenDesc(answer)} vardı."
            val step2 = "2. Adım: Diğer şıklardaki şekillerin ya rengi ya da şekli farklıdır."
            val resultLine = "Sonuç: Doğru cevap ${optionLabels[correctIdx]} şıkkındaki ${tokenDesc(answer)} olur."

            return BilsemQuestion(
                id = "mem_${level}_$idx",
                category = BilsemCategory.MEMORY,
                level = level,
                questionText = "Soru işareti olan kutuda hangi şekil vardı?",
                hintText = "Renkleri ve şekillerin yerini gözünün önüne getir!",
                explanationText = "$step1 $step2",
                solutionSteps = listOf(step1, step2, resultLine),
                promptVisual = PuzzlePromptVisual.MemoryPrompt(studyBoard, recallBoard),
                options = options,
                correctOptionIndex = correctIdx,
                isMemoryPhaseQuestion = true
            )
        } else {
            val wrong1 = tokens.toMutableList().apply {
                val tmp = this[0]
                this[0] = this[lastIndex]
                this[lastIndex] = tmp
            }
            val wrong2 = tokens.toMutableList().apply {
                val tmp = this[1]
                this[1] = this[2 % size]
                this[2 % size] = tmp
            }
            val wrong3 = tokens.toMutableList().apply {
                this[0] = this[0].copy(color = colors[(colors.indexOf(this[0].color) + 2) % colors.size])
            }

            val (options, correctIdx) = buildUniqueOptions(
                correct = studyBoard,
                candidates = listOf(
                    VisualTile.ShapeGrid(rows, cols, wrong1),
                    VisualTile.ShapeGrid(rows, cols, wrong2),
                    VisualTile.ShapeGrid(rows, cols, wrong3)
                ),
                rng = rng
            )

            val step1 = "1. Adım: Köşedeki ilk şekil ${tokenDesc(tokens.first())}, son şekil ise ${tokenDesc(tokens.last())} idi."
            val step2 = "2. Adım: Diğer şıklarda şekillerin yeri değiştirilmiş veya renkleri bozulmuştur."
            val resultLine = "Sonuç: Az önce gördüğün tabloyla birebir aynı olan kart ${optionLabels[correctIdx]} şıkkıdır."

            return BilsemQuestion(
                id = "mem_${level}_$idx",
                category = BilsemCategory.MEMORY,
                level = level,
                questionText = "Az önce gördüğün tablo hangisiydi?",
                hintText = "Köşelerdeki şekillerin yerlerini hatırlamaya çalış!",
                explanationText = "$step1 $step2",
                solutionSteps = listOf(step1, step2, resultLine),
                promptVisual = PuzzlePromptVisual.MemoryPrompt(studyBoard, null),
                options = options,
                correctOptionIndex = correctIdx,
                isMemoryPhaseQuestion = true
            )
        }
    }

    private fun generatePartWholeQuestion(level: Int, idx: Int, rng: Random): BilsemQuestion {
        val colors = allColors.shuffled(rng)
        val c0 = colors[0]
        val c1 = colors[1]
        val c2 = colors[2]

        val fullGrid = MutableList(16) { c0 }
        val ruleDesc: String
        when (level) {
            1 -> {
                for (r in 0 until 4) {
                    for (c in 0 until 4) {
                        fullGrid[r * 4 + c] = if ((r + c) % 2 == 0) c0 else c1
                    }
                }
                ruleDesc = "Desen bir ${c0.trName}, bir ${c1.trName} dama tahtası gibi ilerliyor."
            }
            2 -> {
                for (r in 0 until 4) {
                    for (c in 0 until 4) {
                        val isInner = (r in 1..2 && c in 1..2)
                        fullGrid[r * 4 + c] = if (isInner) c1 else c0
                    }
                }
                ruleDesc = "Ortadaki 4 kare ${c1.trName}, etrafındaki çerçeve karelerin tamamı ${c0.trName} renklidir."
            }
            else -> {
                for (r in 0 until 4) {
                    for (c in 0 until 4) {
                        fullGrid[r * 4 + c] = when {
                            r == c || r + c == 3 -> c1
                            r == 0 || r == 3 -> c0
                            else -> c2
                        }
                    }
                }
                ruleDesc = "Çapraz köşegenler ${c1.trName}, üst ve alt kenarlar ${c0.trName}, yan iç kareler ise ${c2.trName} renklidir."
            }
        }

        val answerCells = listOf(
            fullGrid[2 * 4 + 2],
            fullGrid[2 * 4 + 3],
            fullGrid[3 * 4 + 2],
            fullGrid[3 * 4 + 3]
        )
        val promptCells: List<TileColor?> = fullGrid.mapIndexed { index, color ->
            val r = index / 4
            val c = index % 4
            if (r >= 2 && c >= 2) null else color
        }

        val wrong1 = listOf(answerCells[1], answerCells[0], answerCells[3], answerCells[2])
        val wrong2 = listOf(answerCells[3], answerCells[2], answerCells[1], answerCells[0])
        val wrong3 = listOf(c2, answerCells[1], answerCells[2], c2)

        val correctTile = VisualTile.PixelPattern(2, 2, answerCells)
        val (options, correctIdx) = buildUniqueOptions(
            correct = correctTile,
            candidates = listOf(
                VisualTile.PixelPattern(2, 2, wrong1),
                VisualTile.PixelPattern(2, 2, wrong2),
                VisualTile.PixelPattern(2, 2, wrong3)
            ),
            rng = rng
        )

        val step1 = "1. Adım (Bütün Desen): $ruleDesc"
        val step2 = "2. Adım (Eksik Köşe): Sağ alt köşeye gelecek 2x2 parçanın sol üst karesi ${answerCells[0].trName}, sağ alt karesi ${answerCells[3].trName} olmalıdır."
        val resultLine = "Sonuç: Deseni kusursuz tamamlayan parça ${optionLabels[correctIdx]} şıkkıdır."

        return BilsemQuestion(
            id = "pw_${level}_$idx",
            category = BilsemCategory.PART_WHOLE,
            level = level,
            questionText = "Büyük desenin sağ alt köşesini hangi parça tamamlar?",
            hintText = "Üstteki ve soldaki renklerin nasıl devam ettiğini takip et!",
            explanationText = "$step1 $step2",
            solutionSteps = listOf(step1, step2, resultLine),
            promptVisual = PuzzlePromptVisual.PartWholeQuilt(4, 4, promptCells),
            options = options,
            correctOptionIndex = correctIdx
        )
    }

    private fun generateCodingQuestion(level: Int, idx: Int, rng: Random): BilsemQuestion {
        val shapes = basicShapes.shuffled(rng)
        val colors = allColors.shuffled(rng)

        val srcTokens = listOf(
            ShapeToken(shapes[0], colors[0]),
            ShapeToken(shapes[1], colors[1]),
            ShapeToken(shapes[2], colors[2])
        )
        val codeTokens = if (level == 1) {
            listOf(
                ShapeToken(ShapeKind.CIRCLE, colors[3], innerDots = 1),
                ShapeToken(ShapeKind.CIRCLE, colors[3], innerDots = 2),
                ShapeToken(ShapeKind.CIRCLE, colors[3], innerDots = 3)
            )
        } else {
            listOf(
                ShapeToken(ShapeKind.ARROW, colors[3], rotationDeg = 0f),
                ShapeToken(ShapeKind.ARROW, colors[4], rotationDeg = 90f),
                ShapeToken(ShapeKind.ARROW, colors[5], rotationDeg = 180f)
            )
        }

        val legend = srcTokens.zip(codeTokens).map { (s, c) ->
            VisualTile.SingleShape(s) to VisualTile.SingleShape(c)
        }

        val queryIndices = listOf(0, 1, 2).shuffled(rng)
        val promptItems = queryIndices.map { VisualTile.SingleShape(srcTokens[it]) }
        val correctSequence = queryIndices.map { codeTokens[it] }

        val wrong1 = listOf(correctSequence[1], correctSequence[0], correctSequence[2])
        val wrong2 = listOf(correctSequence[0], correctSequence[2], correctSequence[1])
        val wrong3 = listOf(correctSequence[2], correctSequence[1], correctSequence[0])

        val (options, correctIdx) = buildUniqueOptions(
            correct = VisualTile.MultiShape(correctSequence),
            candidates = listOf(
                VisualTile.MultiShape(wrong1),
                VisualTile.MultiShape(wrong2),
                VisualTile.MultiShape(wrong3)
            ),
            rng = rng
        )

        val step1 = "1. Adım (Şifre Anahtarı): Yukarıdaki anahtardan her şeklin karşılığını sırayla bul."
        val step2 = "2. Adım (Sıralama): İlk şekil '${tokenDesc(srcTokens[queryIndices[0]])}' → '${tokenDesc(correctSequence[0])}', ikinci → '${tokenDesc(correctSequence[1])}', üçüncü → '${tokenDesc(correctSequence[2])}'."
        val resultLine = "Sonuç: Doğru şifre dizilimi ${optionLabels[correctIdx]} şıkkındadır."

        return BilsemQuestion(
            id = "cod_${level}_$idx",
            category = BilsemCategory.CODING,
            level = level,
            questionText = "Anahtara göre bu şekillerin şifresi hangisidir?",
            hintText = "Önce en soldaki şeklin anahtardaki karşılığını bul!",
            explanationText = "$step1 $step2",
            solutionSteps = listOf(step1, step2, resultLine),
            promptVisual = PuzzlePromptVisual.VisualCipher(legend, promptItems),
            options = options,
            correctOptionIndex = correctIdx
        )
    }

    private fun generateRotationQuestion(level: Int, idx: Int, rng: Random): BilsemQuestion {
        val colors = allColors.shuffled(rng)
        val turnDeg = when (level) {
            1 -> if (idx % 2 == 0) 90 else 180
            2 -> listOf(90, 180, 270).random(rng)
            else -> listOf(90, 270).random(rng)
        }
        val dirLabel = when (turnDeg) {
            90 -> "90° Saat Yönünde Çevir"
            180 -> "180° Yarım Tur Çevir"
            else -> "90° Sola (Saat Yönü Tersi) Çevir"
        }

        if (level == 1) {
            val figure = asymmetricFigures.random(rng)
            val source = VisualTile.CompositeSilhouette(figure, isShadow = false, rotationDeg = 0f)
            val answer = VisualTile.CompositeSilhouette(figure, isShadow = false, rotationDeg = turnDeg.toFloat())
            val distractors = listOf(0f, 90f, 180f, 270f)
                .filter { it != turnDeg.toFloat() }
                .map { VisualTile.CompositeSilhouette(figure, isShadow = false, rotationDeg = it) }

            val (options, correctIdx) = buildUniqueOptions(answer, distractors, rng)
            val step1 = "1. Adım: ${figure.trName} resmini saat kadranı gibi hayal et."
            val step2 = "2. Adım: '$dirLabel' komutu uygulandığında üst kısım ${if (turnDeg == 90) "sağa" else "aşağıya"} doğru bakar."
            val resultLine = "Sonuç: Doğru döndürülmüş şekil ${optionLabels[correctIdx]} şıkkıdır."

            return BilsemQuestion(
                id = "rot_${level}_$idx",
                category = BilsemCategory.ROTATION,
                level = level,
                questionText = "Bu şekli döndürürsek nasıl görünür?",
                hintText = "Şeklin en uç kısmının nereye döneceğini parmağınla takip et!",
                explanationText = "$step1 $step2",
                solutionSteps = listOf(step1, step2, resultLine),
                promptVisual = PuzzlePromptVisual.RotationPrompt(source, turnDeg, dirLabel),
                options = options,
                correctOptionIndex = correctIdx
            )
        } else {
            // Rotate a 3x3 asymmetric L-shape / T-hook PixelPattern
            val c1 = colors[0]
            val c2 = colors[1]
            val baseCells = MutableList<TileColor?>(9) { null }
            baseCells[0] = c1; baseCells[3] = c1; baseCells[6] = c1; baseCells[7] = c2
            if (level == 3) baseCells[2] = c2

            fun rotateCellsCW(cells: List<TileColor?>, times: Int): List<TileColor?> {
                var curr = cells
                repeat(times) {
                    val next = MutableList<TileColor?>(9) { null }
                    for (r in 0 until 3) {
                        for (c in 0 until 3) {
                            next[c * 3 + (2 - r)] = curr[r * 3 + c]
                        }
                    }
                    curr = next
                }
                return curr
            }

            val times = turnDeg / 90
            val answerCells = rotateCellsCW(baseCells, times)
            val distractors = listOf(1, 2, 3, 0)
                .filter { it != times }
                .map { VisualTile.PixelPattern(3, 3, rotateCellsCW(baseCells, it)) }

            val sourceTile = VisualTile.PixelPattern(3, 3, baseCells)
            val answerTile = VisualTile.PixelPattern(3, 3, answerCells)
            val (options, correctIdx) = buildUniqueOptions(answerTile, distractors, rng)

            val step1 = "1. Adım: ${c1.trName} renkli uzun çubuğun başlangıçta sol kenarda olduğuna dikkat et."
            val step2 = "2. Adım: '$dirLabel' uygulandığında ${c1.trName} çubuk ve ${c2.trName} uç kare aynı yönde döner."
            val resultLine = "Sonuç: Döndürme sonucu oluşan desen ${optionLabels[correctIdx]} şıkkındadır."

            return BilsemQuestion(
                id = "rot_${level}_$idx",
                category = BilsemCategory.ROTATION,
                level = level,
                questionText = "Deseni belirtilen yönde döndürürsek hangisi olur?",
                hintText = "Önce uzun renkli kenarın nereye döneceğini bul!",
                explanationText = "$step1 $step2",
                solutionSteps = listOf(step1, step2, resultLine),
                promptVisual = PuzzlePromptVisual.RotationPrompt(sourceTile, turnDeg, dirLabel),
                options = options,
                correctOptionIndex = correctIdx
            )
        }
    }

    private fun generateCubeCountingQuestion(level: Int, idx: Int, rng: Random): BilsemQuestion {
        val cubeColor = allColors.random(rng)
        val gridSize = if (level == 1) 2 else 3
        val heights = MutableList(gridSize * gridSize) { 0 }

        when (level) {
            1 -> {
                // 2x2 grid, max height 2, total 3..6 cubes
                heights[0] = rng.nextInt(1, 3)
                heights[1] = rng.nextInt(1, 2)
                heights[2] = rng.nextInt(1, 3)
                heights[3] = rng.nextInt(0, 2)
            }
            2 -> {
                // 3x3 staircase / L-tower, total 6..10 cubes
                heights[0] = 3
                heights[1] = 2
                heights[3] = 2
                heights[4] = rng.nextInt(1, 3)
                heights[6] = 1
                heights[2] = rng.nextInt(0, 2)
            }
            else -> {
                // 3x3 taller multi-stack, total 9..15 cubes
                heights[0] = 3
                heights[1] = rng.nextInt(2, 4)
                heights[3] = 3
                heights[4] = 2
                heights[2] = rng.nextInt(1, 3)
                heights[6] = rng.nextInt(1, 3)
                heights[7] = 1
                heights[8] = rng.nextInt(0, 2)
            }
        }

        val totalCubes = heights.sum()
        val floor1 = heights.count { it >= 1 }
        val floor2 = heights.count { it >= 2 }
        val floor3 = heights.count { it >= 3 }

        val candidates = listOf(
            totalCubes - 1,
            totalCubes + 1,
            totalCubes + 2,
            (totalCubes - 2).coerceAtLeast(1)
        ).distinct().filter { it != totalCubes && it > 0 }

        val (options, correctIdx) = buildUniqueOptions(
            correct = VisualTile.NumberBadge(totalCubes, cubeColor),
            candidates = candidates.map { VisualTile.NumberBadge(it, cubeColor) },
            rng = rng
        )

        val step1 = "1. Adım (1. Kat - Taban): En altta görünen ve üsttekileri taşıyan $floor1 adet küp vardır."
        val upperText = if (floor3 > 0) {
            "2. katta $floor2 küp, 3. katta $floor3 küp bulunuyor."
        } else {
            "2. katta $floor2 adet küp bulunuyor."
        }
        val step2 = "2. Adım (Üst Katlar): $upperText"
        val resultLine = "Sonuç: Katları toplarsak ($floor1 + $floor2${if (floor3 > 0) " + $floor3" else ""} = $totalCubes), doğru cevap ${optionLabels[correctIdx]} şıkkıdır."

        return BilsemQuestion(
            id = "cub_${level}_$idx",
            category = BilsemCategory.CUBE_COUNTING,
            level = level,
            questionText = "Bu yapıda toplam kaç tane küp vardır?",
            hintText = "Yüksek kulelerin altında gizli duran alt kat küplerini saymayı unutma!",
            explanationText = "$step1 $step2",
            solutionSteps = listOf(step1, step2, resultLine),
            promptVisual = PuzzlePromptVisual.TargetTile(
                VisualTile.CubeStack(gridSize, heights, cubeColor)
            ),
            options = options,
            correctOptionIndex = correctIdx
        )
    }

    private fun buildUniqueOptions(
        correct: VisualTile,
        candidates: List<VisualTile>,
        rng: Random
    ): Pair<List<VisualTile>, Int> {
        val uniqueDistractors = candidates.distinct().filter { it != correct }.take(3).toMutableList()
        var fallbackCounter = 0
        while (uniqueDistractors.size < 3) {
            val fallback: VisualTile = when (correct) {
                is VisualTile.PixelPattern -> {
                    val mutated = correct.cells.toMutableList()
                    if (mutated.isNotEmpty()) {
                        val i = fallbackCounter % mutated.size
                        mutated[i] = allColors[(fallbackCounter + 3) % allColors.size]
                    }
                    VisualTile.PixelPattern(correct.rows, correct.cols, mutated)
                }
                is VisualTile.MultiShape -> {
                    val mutated = correct.tokens.toMutableList()
                    if (mutated.isNotEmpty()) {
                        mutated[0] = mutated[0].copy(color = allColors[(fallbackCounter + 1) % allColors.size])
                    }
                    VisualTile.MultiShape(mutated)
                }
                is VisualTile.NumberBadge -> {
                    VisualTile.NumberBadge(correct.number + fallbackCounter + 1, correct.color)
                }
                is VisualTile.CompositeSilhouette -> {
                    val figs = SilhouetteFigure.entries
                    VisualTile.CompositeSilhouette(
                        figure = figs[(correct.figure.ordinal + fallbackCounter + 1) % figs.size],
                        isShadow = correct.isShadow,
                        rotationDeg = correct.rotationDeg
                    )
                }
                else -> VisualTile.SingleShape(
                    ShapeToken(
                        shape = basicShapes[fallbackCounter % basicShapes.size],
                        color = allColors[(fallbackCounter + 2) % allColors.size],
                        innerDots = (fallbackCounter % 3) + 1
                    )
                )
            }
            if (fallback != correct && fallback !in uniqueDistractors) {
                uniqueDistractors.add(fallback)
            }
            fallbackCounter++
        }
        val all = (uniqueDistractors + correct).shuffled(rng)
        return all to all.indexOf(correct)
    }
}
