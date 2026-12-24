package com.paper.thaleia.domain

/**
 * Shared Pregnancy Development Database content model and parser.
 *
 * The database is a bundled read-only JSON asset ("assets/baby/development.json"). It is
 * independent of the UI and has no runtime service or network access. Gestational week and
 * day, the current stage and the week windows stay in "Pregnancy.kt" and "BabyDevelopment.kt".
 * The JSON only holds educational content keyed by the fixed stage ids.
 *
 * The parser is small and pure Kotlin, so unit tests can read and validate the asset
 * directly without a new dependency.
 *
 * Every health text needs at least one valid source id. Texts exist in English and French.
 */

data class LocalizedText(
    val en: String,
    val fr: String,
) {
    fun resolve(language: String): String = if (language.startsWith("fr")) fr else en
}

data class BabySource(
    val id: String,
    val name: String,
    val publisher: String,
    val url: String,
    val checkedOn: String,
)

enum class BabyLengthBasis(val jsonName: String) {
    CROWN_RUMP("crown_rump"),
    CROWN_HEEL("crown_heel"),
}

data class BabyLengthRange(
    val fromMm: Int,
    val toMm: Int,
    val basis: BabyLengthBasis,
    val sourceId: String,
)

data class BabyWeightRange(
    val fromG: Int,
    val toG: Int,
    val sourceId: String,
)

data class BabyContentItem(
    val text: LocalizedText,
    val sourceIds: List<String>,
)

/** Topic of a "This week's discoveries" item. */
enum class BabyDiscoveryAspect(val jsonName: String) {
    DEVELOPING("developing"),
    PERCEIVES("perceives"),
    SENSES("senses"),
    ABILITIES("abilities"),
    FACT("fact"),
}

data class BabyDiscoveryItem(
    val aspect: BabyDiscoveryAspect,
    val text: LocalizedText,
    val sourceIds: List<String>,
)

data class BabyStageContent(
    val id: String,
    val modelId: String,
    val animations: List<String>,
    val title: LocalizedText,
    val summary: LocalizedText,
    val description: LocalizedText,
    val length: BabyLengthRange?,
    val weight: BabyWeightRange?,
    val milestones: List<BabyContentItem>,
    val organsAndSenses: List<BabyContentItem>,
    val discoveries: List<BabyDiscoveryItem>,
    val sourceIds: List<String>,
    val validatedOn: String,
)

data class BabyFramework(
    val gestationalAgeBasis: String,
    val embryonicPeriodEndWeek: Int,
    val trimesterFirstEndWeek: Int,
    val trimesterSecondEndWeek: Int,
    val motherPhaseIds: List<String>,
    val motherPhaseEndWeeks: List<Int>,
)

data class BabyDevelopmentDatabase(
    val schemaVersion: Int,
    val validatedOn: String,
    val framework: BabyFramework,
    val sources: List<BabySource>,
    val stages: List<BabyStageContent>,
) {
    private val stagesById: Map<String, BabyStageContent> by lazy { stages.associateBy { it.id } }
    private val sourcesById: Map<String, BabySource> by lazy { sources.associateBy { it.id } }

    fun stage(stageId: String): BabyStageContent? = stagesById[stageId]

    fun source(sourceId: String): BabySource? = sourcesById[sourceId]

    /** Source names for a stage, in the order of its source ids, without duplicates. */
    fun sourceNames(stage: BabyStageContent): List<String> =
        stage.sourceIds.distinct().mapNotNull { sourcesById[it]?.name }

    /** Full source entries for a stage, in the order of its source ids, without duplicates. */
    fun sources(stage: BabyStageContent): List<BabySource> =
        stage.sourceIds.distinct().mapNotNull { sourcesById[it] }
}

const val BABY_DEVELOPMENT_SCHEMA_VERSION = 2

/** All fixed stage ids that the database must contain. The after due date stage is included. */
val REQUIRED_BABY_STAGE_IDS: List<String> =
    BABY_DEVELOPMENT_STAGES.map { it.id } + BABY_STAGE_AFTER_DUE_DATE_ID

/** Parses and validates the bundled development database. Throws [IllegalArgumentException] on bad data. */
fun parseBabyDevelopmentDatabase(json: String): BabyDevelopmentDatabase {
    val root = MiniJson(json).parse() as? Map<*, *> ?: fail("Root must be an object")
    val schemaVersion = root.int("schemaVersion")
    require(schemaVersion == BABY_DEVELOPMENT_SCHEMA_VERSION) {
        "Unsupported schemaVersion: $schemaVersion"
    }
    val validatedOn = root.nonBlankString("validatedOn")
    val sources = root.array("sources").map { parseSource(it) }
    require(sources.isNotEmpty()) { "sources must not be empty" }
    val sourceIds = sources.map { it.id }
    require(sourceIds.size == sourceIds.toSet().size) { "Duplicate source id" }

    val frameworkObject = root.obj("framework")
    val framework = BabyFramework(
        gestationalAgeBasis = frameworkObject.nonBlankString("gestationalAgeBasis"),
        embryonicPeriodEndWeek = frameworkObject.int("embryonicPeriodEndWeek"),
        trimesterFirstEndWeek = frameworkObject.int("trimesterFirstEndWeek"),
        trimesterSecondEndWeek = frameworkObject.int("trimesterSecondEndWeek"),
        motherPhaseIds = frameworkObject.array("motherPhaseIds").map { it as? String ?: fail("Phase id must be a string") },
        motherPhaseEndWeeks = frameworkObject.array("motherPhaseEndWeeks").map { it.asInt("motherPhaseEndWeeks") },
    )

    val validSourceIds = sourceIds.toSet()
    val stages = root.array("stages").map { parseStage(it, validSourceIds) }
    val stageIds = stages.map { it.id }
    require(stageIds.size == stageIds.toSet().size) { "Duplicate stage id" }
    require(stageIds.toSet() == REQUIRED_BABY_STAGE_IDS.toSet()) {
        "Stage ids must match the fixed baby development stages exactly"
    }

    return BabyDevelopmentDatabase(
        schemaVersion = schemaVersion,
        validatedOn = validatedOn,
        framework = framework,
        sources = sources,
        stages = stages,
    )
}

private fun parseSource(value: Any?): BabySource {
    val obj = value as? Map<*, *> ?: fail("Source must be an object")
    return BabySource(
        id = obj.nonBlankString("id"),
        name = obj.nonBlankString("name"),
        publisher = obj.nonBlankString("publisher"),
        url = obj.nonBlankString("url"),
        checkedOn = obj.nonBlankString("checkedOn"),
    )
}

private fun parseStage(value: Any?, validSourceIds: Set<String>): BabyStageContent {
    val obj = value as? Map<*, *> ?: fail("Stage must be an object")
    val id = obj.nonBlankString("id")
    val lengthObj = obj["length"]
    val length = if (lengthObj == null || lengthObj == MiniJson.NULL) {
        null
    } else {
        val range = lengthObj as? Map<*, *> ?: fail("Stage $id: length must be an object or null")
        BabyLengthRange(
            fromMm = range.int("fromMm"),
            toMm = range.int("toMm"),
            basis = when (val basis = range.nonBlankString("basis")) {
                BabyLengthBasis.CROWN_RUMP.jsonName -> BabyLengthBasis.CROWN_RUMP
                BabyLengthBasis.CROWN_HEEL.jsonName -> BabyLengthBasis.CROWN_HEEL
                else -> fail("Stage $id: unknown length basis $basis")
            },
            sourceId = range.nonBlankString("sourceId").also { requireSource(id, it, validSourceIds) },
        ).also {
            require(it.fromMm in 0..1000 && it.toMm >= it.fromMm) {
                "Stage $id: invalid length range ${it.fromMm}..${it.toMm}"
            }
        }
    }
    val weightObj = obj["weight"]
    val weight = if (weightObj == null || weightObj == MiniJson.NULL) {
        null
    } else {
        val range = weightObj as? Map<*, *> ?: fail("Stage $id: weight must be an object or null")
        BabyWeightRange(
            fromG = range.int("fromG"),
            toG = range.int("toG"),
            sourceId = range.nonBlankString("sourceId").also { requireSource(id, it, validSourceIds) },
        ).also {
            require(it.fromG in 0..10_000 && it.toG >= it.fromG) {
                "Stage $id: invalid weight range ${it.fromG}..${it.toG}"
            }
        }
    }
    val milestoneList = obj.array("milestones").map { parseContentItem(id, it, validSourceIds) }
    val organList = obj.array("organsAndSenses").map { parseContentItem(id, it, validSourceIds) }
    val discoveryList = obj.array("discoveries").map { parseDiscoveryItem(id, it, validSourceIds) }
    require(discoveryList.isNotEmpty()) { "Stage $id: discoveries must not be empty" }
    val stageSourceIds = obj.stringList("sourceIds")
    require(stageSourceIds.isNotEmpty()) { "Stage $id: sourceIds must not be empty" }
    stageSourceIds.forEach { requireSource(id, it, validSourceIds) }
    return BabyStageContent(
        id = id,
        modelId = obj.nonBlankString("modelId"),
        animations = obj.stringList("animations"),
        title = obj.localized("title", id),
        summary = obj.localized("summary", id),
        description = obj.localized("description", id),
        length = length,
        weight = weight,
        milestones = milestoneList,
        organsAndSenses = organList,
        discoveries = discoveryList,
        sourceIds = stageSourceIds,
        validatedOn = obj.nonBlankString("validatedOn"),
    )
}

private fun parseContentItem(stageId: String, value: Any?, validSourceIds: Set<String>): BabyContentItem {
    val obj = value as? Map<*, *> ?: fail("Stage $stageId: content item must be an object")
    val sourceIds = obj.stringList("sourceIds")
    require(sourceIds.isNotEmpty()) { "Stage $stageId: content item needs at least one source id" }
    sourceIds.forEach { requireSource(stageId, it, validSourceIds) }
    return BabyContentItem(
        text = obj.localized("text", stageId),
        sourceIds = sourceIds,
    )
}

private fun parseDiscoveryItem(stageId: String, value: Any?, validSourceIds: Set<String>): BabyDiscoveryItem {
    val obj = value as? Map<*, *> ?: fail("Stage $stageId: discovery item must be an object")
    val aspectName = obj.nonBlankString("aspect")
    val aspect = BabyDiscoveryAspect.entries.firstOrNull { it.jsonName == aspectName }
        ?: fail("Stage $stageId: unknown discovery aspect $aspectName")
    val sourceIds = obj.stringList("sourceIds")
    require(sourceIds.isNotEmpty()) { "Stage $stageId: discovery item needs at least one source id" }
    sourceIds.forEach { requireSource(stageId, it, validSourceIds) }
    return BabyDiscoveryItem(
        aspect = aspect,
        text = obj.localized("text", stageId),
        sourceIds = sourceIds,
    )
}

private fun requireSource(stageId: String, sourceId: String, validSourceIds: Set<String>) {
    require(sourceId in validSourceIds) { "Stage $stageId: unknown source id $sourceId" }
}

private fun Map<*, *>.localized(key: String, stageId: String): LocalizedText {
    val obj = obj(key)
    val text = LocalizedText(
        en = obj.nonBlankString("en"),
        fr = obj.nonBlankString("fr"),
    )
    require(text.en.isNotBlank() && text.fr.isNotBlank()) {
        "Stage $stageId: $key needs English and French text"
    }
    return text
}

private fun Map<*, *>.obj(key: String): Map<*, *> =
    this[key] as? Map<*, *> ?: fail("Missing or invalid object: $key")

private fun Map<*, *>.array(key: String): List<*> =
    this[key] as? List<*> ?: fail("Missing or invalid array: $key")

private fun Map<*, *>.int(key: String): Int = this[key].asInt(key)

private fun Any?.asInt(key: String): Int {
    val number = this as? Double ?: fail("Expected number for $key")
    val intValue = number.toInt()
    require(number == intValue.toDouble()) { "Expected whole number for $key" }
    return intValue
}

private fun Map<*, *>.nonBlankString(key: String): String {
    val text = this[key] as? String ?: fail("Missing or invalid string: $key")
    require(text.isNotBlank()) { "Blank string for $key" }
    return text
}

private fun Map<*, *>.stringList(key: String): List<String> =
    array(key).map { it as? String ?: fail("Expected string list for $key") }

private fun fail(message: String): Nothing = throw IllegalArgumentException(message)

/**
 * Minimal JSON reader for the bundled database (objects, arrays, strings, numbers, booleans,
 * null). It reads the whole text once and returns Kotlin maps and lists.
 */
internal class MiniJson(private val text: String) {
    private var index = 0

    fun parse(): Any? {
        val value = readValue()
        skipWhitespace()
        require(index == text.length) { "Unexpected content after JSON value at $index" }
        return value
    }

    private fun readValue(): Any? {
        skipWhitespace()
        require(index < text.length) { "Unexpected end of JSON" }
        return when (val ch = text[index]) {
            '{' -> readObject()
            '[' -> readArray()
            '"' -> readString()
            't' -> readLiteral("true", true)
            'f' -> readLiteral("false", false)
            'n' -> readLiteral("null", NULL)
            else -> if (ch == '-' || ch.isDigit()) readNumber() else fail("Unexpected character '$ch' at $index")
        }
    }

    private fun readObject(): Map<String, Any?> {
        index++ // {
        val result = LinkedHashMap<String, Any?>()
        skipWhitespace()
        if (peek() == '}') {
            index++
            return result
        }
        while (true) {
            skipWhitespace()
            require(peek() == '"') { "Expected object key at $index" }
            val key = readString()
            skipWhitespace()
            require(peek() == ':') { "Expected ':' at $index" }
            index++
            val value = readValue()
            require(!result.containsKey(key)) { "Duplicate key $key" }
            result[key] = value
            skipWhitespace()
            when (peek()) {
                ',' -> index++
                '}' -> {
                    index++
                    return result
                }
                else -> fail("Expected ',' or '}' at $index")
            }
        }
    }

    private fun readArray(): List<Any?> {
        index++ // [
        val result = ArrayList<Any?>()
        skipWhitespace()
        if (peek() == ']') {
            index++
            return result
        }
        while (true) {
            result.add(readValue())
            skipWhitespace()
            when (peek()) {
                ',' -> index++
                ']' -> {
                    index++
                    return result
                }
                else -> fail("Expected ',' or ']' at $index")
            }
        }
    }

    private fun readString(): String {
        index++ // opening quote
        val builder = StringBuilder()
        while (index < text.length) {
            val ch = text[index++]
            when (ch) {
                '"' -> return builder.toString()
                '\\' -> {
                    require(index < text.length) { "Unfinished escape sequence" }
                    when (val escaped = text[index++]) {
                        '"' -> builder.append('"')
                        '\\' -> builder.append('\\')
                        '/' -> builder.append('/')
                        'b' -> builder.append('\b')
                        'f' -> builder.append('\u000C')
                        'n' -> builder.append('\n')
                        'r' -> builder.append('\r')
                        't' -> builder.append('\t')
                        'u' -> {
                            require(index + 4 <= text.length) { "Invalid unicode escape" }
                            val hex = text.substring(index, index + 4)
                            builder.append(hex.toInt(16).toChar())
                            index += 4
                        }
                        else -> fail("Unknown escape '\\$escaped'")
                    }
                }
                else -> builder.append(ch)
            }
        }
        fail("Unterminated string")
    }

    private fun readNumber(): Double {
        val start = index
        if (peek() == '-') index++
        while (index < text.length && text[index].isDigit()) index++
        if (index < text.length && text[index] == '.') {
            index++
            while (index < text.length && text[index].isDigit()) index++
        }
        if (index < text.length && (text[index] == 'e' || text[index] == 'E')) {
            index++
            if (index < text.length && (text[index] == '+' || text[index] == '-')) index++
            while (index < text.length && text[index].isDigit()) index++
        }
        return text.substring(start, index).toDoubleOrNull() ?: fail("Invalid number at $start")
    }

    private fun readLiteral(literal: String, value: Any?): Any? {
        require(text.startsWith(literal, index)) { "Invalid literal at $index" }
        index += literal.length
        return value
    }

    private fun peek(): Char? = text.getOrNull(index)

    private fun skipWhitespace() {
        while (index < text.length && text[index].isWhitespace()) index++
    }

    companion object {
        val NULL = Any()
    }
}
