package com.example.data.knowledge

data class GlossaryTerm(
    val id: String,
    val term: String,
    val aliases: List<String> = emptyList(),
    val category: String, // e.g., "Hormone", "Cycle Phase", "Body Process"
    val simpleDefinition: String,
    val cycleConnection: String,
    val relatedTermIds: List<String> = emptyList()
)

data class GlossaryMatch(
    val term: GlossaryTerm,
    val range: IntRange
)

/**
 * Tiny offline dictionary behind the Cycle Wiki. Everything lives in Kotlin,
 * so tapping a term works with no network at all.
 */
object CycleGlossary {

    private val terms: List<GlossaryTerm> = listOf(
        GlossaryTerm(
            id = "estrogen",
            term = "Estrogen",
            aliases = listOf("estradiol"),
            category = "Hormone",
            simpleDefinition = "One of the main cycle hormones. It helps thicken the uterine lining and sets the stage for an egg to be released.",
            cycleConnection = "Estrogen climbs during the follicular phase, peaks just before ovulation, and dips again in the luteal phase.",
            relatedTermIds = listOf("progesterone", "follicle", "ovulatory-phase", "endometrium")
        ),
        GlossaryTerm(
            id = "progesterone",
            term = "Progesterone",
            category = "Hormone",
            simpleDefinition = "The warming, steadying hormone that takes over after ovulation. It supports the uterine lining in case of pregnancy.",
            cycleConnection = "It peaks in the middle of the luteal phase, then falls before your period, which is when PMS feelings often show up.",
            relatedTermIds = listOf("corpus-luteum", "luteal-phase", "basal-body-temperature", "estrogen")
        ),
        GlossaryTerm(
            id = "lh",
            term = "LH",
            aliases = listOf("luteinizing hormone"),
            category = "Hormone",
            simpleDefinition = "A short, sharp signal from the pituitary gland that tells the ovary to release an egg.",
            cycleConnection = "It surges about a day before ovulation. That 'LH surge' is why ovulation trackers watch it so closely.",
            relatedTermIds = listOf("pituitary-gland", "ovulatory-phase", "fsh")
        ),
        GlossaryTerm(
            id = "fsh",
            term = "FSH",
            aliases = listOf("follicle-stimulating hormone"),
            category = "Hormone",
            simpleDefinition = "A hormone that nudges a follicle to grow and mature an egg at the start of a cycle.",
            cycleConnection = "FSH rises early in the follicular phase and has a smaller peak around ovulation alongside LH.",
            relatedTermIds = listOf("follicle", "pituitary-gland", "lh", "follicular-phase")
        ),
        GlossaryTerm(
            id = "prostaglandins",
            term = "Prostaglandins",
            aliases = listOf("prostaglandin"),
            category = "Body Process",
            simpleDefinition = "Local chemical messengers that make smooth muscle contract.",
            cycleConnection = "Your uterus makes them to help shed the lining during your period. The same messengers can cause cramps and looser bowels.",
            relatedTermIds = listOf("menstrual-phase", "inflammation", "endometrium")
        ),
        GlossaryTerm(
            id = "cortisol",
            term = "Cortisol",
            category = "Hormone",
            simpleDefinition = "Your main stress hormone, made by the adrenal glands. It also helps with energy and blood sugar.",
            cycleConnection = "Hormone shifts across the cycle can nudge cortisol, which is part of why stress and sleep can feel different month to month.",
            relatedTermIds = listOf("endocrine-system", "hypothalamus", "serotonin")
        ),
        GlossaryTerm(
            id = "serotonin",
            term = "Serotonin",
            category = "Hormone",
            simpleDefinition = "A chemical messenger in the brain tied to mood, sleep, and appetite.",
            cycleConnection = "Its signaling can shift as estrogen and progesterone move, which may influence mood changes before your period.",
            relatedTermIds = listOf("melatonin", "cortisol", "estrogen")
        ),
        GlossaryTerm(
            id = "melatonin",
            term = "Melatonin",
            category = "Hormone",
            simpleDefinition = "The hormone that tells your body it is nighttime, helping you fall and stay asleep.",
            cycleConnection = "Luteal-phase temperature changes and progesterone can affect sleep quality, so winding down earlier may help.",
            relatedTermIds = listOf("serotonin", "progesterone")
        ),
        GlossaryTerm(
            id = "testosterone",
            term = "Testosterone",
            category = "Hormone",
            simpleDefinition = "A hormone made in small amounts by the ovaries and adrenal glands.",
            cycleConnection = "It nudges upward around ovulation alongside LH, and can contribute to energy and libido.",
            relatedTermIds = listOf("lh", "ovulatory-phase")
        ),
        GlossaryTerm(
            id = "menstrual-phase",
            term = "Menstrual Phase",
            aliases = listOf("menstruation"),
            category = "Cycle Phase",
            simpleDefinition = "The days your uterine lining sheds as your period.",
            cycleConnection = "Day 1 is the first day of full bleeding. Hormones are at their lowest, which is why rest can feel especially good.",
            relatedTermIds = listOf("endometrium", "prostaglandins", "follicular-phase")
        ),
        GlossaryTerm(
            id = "follicular-phase",
            term = "Follicular Phase",
            aliases = listOf("follicular"),
            category = "Cycle Phase",
            simpleDefinition = "The rebuilding stretch after your period, when follicles in the ovary grow.",
            cycleConnection = "Estrogen climbs and energy often follows. It ends with ovulation.",
            relatedTermIds = listOf("follicle", "estrogen", "ovulatory-phase")
        ),
        GlossaryTerm(
            id = "ovulatory-phase",
            term = "Ovulatory Phase",
            aliases = listOf("ovulation", "ovulatory"),
            category = "Cycle Phase",
            simpleDefinition = "The window around the egg being released from the ovary.",
            cycleConnection = "It is modeled as the middle three days of your cycle, when LH surges and fertility is highest.",
            relatedTermIds = listOf("lh", "fertile-window", "follicle")
        ),
        GlossaryTerm(
            id = "luteal-phase",
            term = "Luteal Phase",
            aliases = listOf("luteal"),
            category = "Cycle Phase",
            simpleDefinition = "The second half of the cycle, after ovulation, when the body prepares for a possible pregnancy.",
            cycleConnection = "Progesterone leads, then falls before your period. Many people feel PMS in the late luteal days.",
            relatedTermIds = listOf("progesterone", "corpus-luteum", "basal-body-temperature")
        ),
        GlossaryTerm(
            id = "fertile-window",
            term = "Fertile Window",
            category = "Cycle Phase",
            simpleDefinition = "The few days each cycle when conception is most possible.",
            cycleConnection = "Sperm can live a few days and the egg about a day, so it is roughly the five days before ovulation through ovulation day.",
            relatedTermIds = listOf("ovulatory-phase", "cervical-mucus")
        ),
        GlossaryTerm(
            id = "endometrium",
            term = "Endometrium",
            aliases = listOf("uterine lining"),
            category = "Anatomy",
            simpleDefinition = "The lining inside the uterus that rebuilds each cycle.",
            cycleConnection = "Estrogen thickens it, progesterone stabilizes it, and it sheds during your period if no pregnancy occurs.",
            relatedTermIds = listOf("menstrual-phase", "estrogen", "progesterone")
        ),
        GlossaryTerm(
            id = "corpus-luteum",
            term = "Corpus Luteum",
            category = "Anatomy",
            simpleDefinition = "The temporary gland left behind in the ovary after an egg is released.",
            cycleConnection = "It produces progesterone through the luteal phase. If there is no pregnancy it fades, and your period follows.",
            relatedTermIds = listOf("progesterone", "luteal-phase", "follicle")
        ),
        GlossaryTerm(
            id = "follicle",
            term = "Follicle",
            aliases = listOf("follicles"),
            category = "Anatomy",
            simpleDefinition = "A small sac in the ovary that holds an egg while it matures.",
            cycleConnection = "FSH helps one grow. As it matures it makes more estrogen, then releases the egg at ovulation.",
            relatedTermIds = listOf("fsh", "estrogen", "ovulatory-phase")
        ),
        GlossaryTerm(
            id = "cervical-mucus",
            term = "Cervical Mucus",
            aliases = listOf("cervical fluid"),
            category = "Body Process",
            simpleDefinition = "Fluid made by the cervix that changes texture across the cycle.",
            cycleConnection = "Near ovulation it becomes clear and stretchy to help sperm. After ovulation, progesterone makes it thicker.",
            relatedTermIds = listOf("ovulatory-phase", "fertile-window", "estrogen")
        ),
        GlossaryTerm(
            id = "basal-body-temperature",
            term = "Basal Body Temperature",
            aliases = listOf("BBT", "basal temp", "basal temperature"),
            category = "Body Process",
            simpleDefinition = "Your temperature at complete rest, best taken first thing in the morning.",
            cycleConnection = "Progesterone raises it slightly after ovulation, so tracking it can hint at when ovulation happened.",
            relatedTermIds = listOf("progesterone", "luteal-phase")
        ),
        GlossaryTerm(
            id = "endocrine-system",
            term = "Endocrine System",
            aliases = listOf("endocrine"),
            category = "Body Process",
            simpleDefinition = "The network of glands that make and send hormones around your body.",
            cycleConnection = "It runs your whole cycle through signals between the brain and the ovaries.",
            relatedTermIds = listOf("hypothalamus", "pituitary-gland", "cortisol")
        ),
        GlossaryTerm(
            id = "hypothalamus",
            term = "Hypothalamus",
            category = "Anatomy",
            simpleDefinition = "A small region of the brain that acts as the hormone control center.",
            cycleConnection = "It sends signals to the pituitary gland that start each new cycle.",
            relatedTermIds = listOf("pituitary-gland", "endocrine-system", "fsh")
        ),
        GlossaryTerm(
            id = "pituitary-gland",
            term = "Pituitary Gland",
            aliases = listOf("pituitary"),
            category = "Anatomy",
            simpleDefinition = "A pea-sized gland just below the brain that releases several key hormones.",
            cycleConnection = "It releases FSH and LH, which trigger follicle growth and ovulation.",
            relatedTermIds = listOf("hypothalamus", "fsh", "lh")
        ),
        GlossaryTerm(
            id = "inflammation",
            term = "Inflammation",
            aliases = listOf("inflammatory"),
            category = "Body Process",
            simpleDefinition = "Your body's normal response to change, healing, or irritation.",
            cycleConnection = "Prostaglandins act locally during your period. Gentle warmth and rest can soothe the discomfort they bring.",
            relatedTermIds = listOf("prostaglandins", "menstrual-phase")
        ),
        GlossaryTerm(
            id = "water-retention",
            term = "Water Retention",
            aliases = listOf("fluid retention", "bloating"),
            category = "Body Process",
            simpleDefinition = "Extra fluid your body holds onto, often felt as puffiness or bloating.",
            cycleConnection = "Hormone swings before your period can make you feel bloated. It usually eases once bleeding starts.",
            relatedTermIds = listOf("progesterone", "luteal-phase")
        ),
        GlossaryTerm(
            id = "insulin-sensitivity",
            term = "Insulin Sensitivity",
            aliases = listOf("insulin"),
            category = "Body Process",
            simpleDefinition = "How easily your cells respond to insulin so they can use sugar for energy.",
            cycleConnection = "It can shift across the cycle, which may change cravings and energy. Steady meals with protein and fiber can help.",
            relatedTermIds = listOf("luteal-phase", "cortisol")
        )
    )

    private val byId: Map<String, GlossaryTerm> = terms.associateBy { it.id }

    /** Names and aliases, longest first so specific phrases win over shorter ones. */
    private val matchers: List<Pair<GlossaryTerm, Regex>> = terms
        .flatMap { term ->
            (listOf(term.term) + term.aliases).map { name -> term to name }
        }
        .sortedByDescending { (_, name) -> name.length }
        .map { (term, name) ->
            term to Regex(
                pattern = "(?<![A-Za-z0-9])${Regex.escape(name)}(?![A-Za-z0-9])",
                option = RegexOption.IGNORE_CASE
            )
        }

    fun findById(id: String): GlossaryTerm? = byId[id]

    /** Every glossary entry, for the browse/search index. */
    val allTerms: List<GlossaryTerm> get() = terms

    /**
     * Finds the first occurrence of each distinct term in [text], skipping overlaps,
     * and returns matches sorted by where they appear.
     */
    fun findMatchingTermsInText(text: String): List<GlossaryMatch> {
        if (text.isBlank()) return emptyList()
        val taken = BooleanArray(text.length)
        val matches = mutableListOf<GlossaryMatch>()

        for ((term, regex) in matchers) {
            if (matches.any { it.term.id == term.id }) continue
            val match = regex.find(text) ?: continue
            val range = match.range
            if ((range.first..range.last).any { taken[it] }) continue
            for (index in range) taken[index] = true
            matches += GlossaryMatch(term = term, range = range)
        }

        return matches.sortedBy { it.range.first }
    }
}
