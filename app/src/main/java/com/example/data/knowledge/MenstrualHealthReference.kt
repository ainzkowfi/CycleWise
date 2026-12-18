package com.example.data.knowledge

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class ReferencePhase(
    val id: String,
    val label: String,
    val description: String,
    val timing: String,
    val trackerNote: String,
    val sourceIds: List<String>
)

data class ReferenceSymptom(
    val id: String,
    val label: String,
    val category: String,
    val description: String,
    val possibleTiming: String,
    val sourceIds: List<String>
)

data class FlowLevel(
    val id: String,
    val label: String,
    val description: String,
    val measurement: String
)

data class MenstrualProduct(
    val id: String,
    val label: String,
    val type: String,
    val notes: String,
    val sourceIds: List<String>
)

data class WikiArticle(
    val id: String,
    val title: String,
    val category: String,
    val summary: String,
    val sourceIds: List<String>
)

data class GlossaryEntry(
    val term: String,
    val definition: String,
    val sourceIds: List<String>
)

data class WarningSign(
    val id: String,
    val label: String,
    val recommendation: String,
    val urgency: String,
    val sourceIds: List<String>
)

data class TrackingField(
    val field: String,
    val type: String,
    val required: String,
    val description: String
)

data class ReferenceSource(
    val id: String,
    val organization: String,
    val title: String,
    val published: String,
    val url: String,
    val usedFor: List<String>
)

/**
 * Offline access to the bundled Menstrual Health Tracker starter dataset
 * (cycle phases, symptoms, flow, products, guides, glossary, warning signs,
 * tracking fields, privacy notes and sources). Parsed once from assets.
 */
class MenstrualHealthReference private constructor(
    val datasetName: String,
    val version: String,
    val intendedUse: String,
    val notFor: String,
    val importantNotes: List<String>,
    val phases: List<ReferencePhase>,
    val symptoms: List<ReferenceSymptom>,
    val flowLevels: List<FlowLevel>,
    val products: List<MenstrualProduct>,
    val wikiArticles: List<WikiArticle>,
    val glossary: List<GlossaryEntry>,
    val warningSigns: List<WarningSign>,
    val trackingFields: List<TrackingField>,
    val privacyRecommendations: List<String>,
    val sources: List<ReferenceSource>
) {
    companion object {
        private const val ASSET_NAME = "menstrual_tracker_dataset.json"

        @Volatile
        private var cached: MenstrualHealthReference? = null

        fun get(context: Context): MenstrualHealthReference =
            cached ?: synchronized(this) {
                cached ?: parse(
                    context.applicationContext.assets
                        .open(ASSET_NAME)
                        .bufferedReader()
                        .use { it.readText() }
                ).also { cached = it }
            }

        fun parse(json: String): MenstrualHealthReference {
            val root = JSONObject(json)
            return MenstrualHealthReference(
                datasetName = root.text("dataset_name"),
                version = root.text("version"),
                intendedUse = root.text("intended_use"),
                notFor = root.text("not_for"),
                importantNotes = root.stringList("important_notes"),
                phases = root.objects("cycle_phases") { o ->
                    ReferencePhase(
                        id = o.text("id"),
                        label = o.text("label"),
                        description = o.text("description"),
                        timing = o.text("timing"),
                        trackerNote = o.text("tracker_note"),
                        sourceIds = o.stringList("source_ids")
                    )
                },
                symptoms = root.objects("symptoms") { o ->
                    ReferenceSymptom(
                        id = o.text("id"),
                        label = o.text("label"),
                        category = o.text("category"),
                        description = o.text("description"),
                        possibleTiming = o.text("possible_timing"),
                        sourceIds = o.stringList("source_ids")
                    )
                },
                flowLevels = root.objects("flow_levels") { o ->
                    FlowLevel(
                        id = o.text("id"),
                        label = o.text("label"),
                        description = o.text("description"),
                        measurement = o.text("measurement")
                    )
                },
                products = root.objects("menstrual_products") { o ->
                    MenstrualProduct(
                        id = o.text("id"),
                        label = o.text("label"),
                        type = o.text("type"),
                        notes = o.text("notes"),
                        sourceIds = o.stringList("source_ids")
                    )
                },
                wikiArticles = root.objects("wiki_articles") { o ->
                    WikiArticle(
                        id = o.text("id"),
                        title = o.text("title"),
                        category = o.text("category"),
                        summary = o.text("summary"),
                        sourceIds = o.stringList("source_ids")
                    )
                },
                glossary = root.objects("glossary") { o ->
                    GlossaryEntry(
                        term = o.text("term"),
                        definition = o.text("definition"),
                        sourceIds = o.stringList("source_ids")
                    )
                },
                warningSigns = root.objects("warning_signs") { o ->
                    WarningSign(
                        id = o.text("id"),
                        label = o.text("label"),
                        recommendation = o.text("recommendation"),
                        urgency = o.text("urgency"),
                        sourceIds = o.stringList("source_ids")
                    )
                },
                trackingFields = root.objects("tracking_fields") { o ->
                    TrackingField(
                        field = o.text("field"),
                        type = o.text("type"),
                        required = o.text("required"),
                        description = o.text("description")
                    )
                },
                privacyRecommendations = root.stringList("privacy_recommendations"),
                sources = root.objects("sources") { o ->
                    ReferenceSource(
                        id = o.text("id"),
                        organization = o.text("organization"),
                        title = o.text("title"),
                        published = o.text("published"),
                        url = o.text("url"),
                        usedFor = o.stringList("used_for")
                    )
                }
            )
        }

        private fun JSONObject.text(key: String, fallback: String = ""): String =
            if (isNull(key)) fallback else optString(key, fallback)

        private fun JSONObject.stringList(key: String): List<String> {
            val array: JSONArray = optJSONArray(key) ?: return emptyList()
            return (0 until array.length()).mapNotNull { index ->
                array.optString(index).takeIf { it.isNotBlank() }
            }
        }

        private inline fun <T> JSONObject.objects(key: String, transform: (JSONObject) -> T): List<T> {
            val array: JSONArray = optJSONArray(key) ?: return emptyList()
            return (0 until array.length()).map { transform(array.getJSONObject(it)) }
        }
    }
}
