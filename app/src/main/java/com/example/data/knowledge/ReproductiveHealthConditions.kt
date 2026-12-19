package com.example.data.knowledge

/** A single plain-language entry in the offline reproductive health library. */
data class HealthTopic(
    val heading: String,
    val body: String
)

/** A named collection of [HealthTopic]s shown as one sheet in the Health Library. */
data class HealthTopicGroup(
    val id: String,
    val title: String,
    /** One sentence tying the group back to the cycle, shown in the wiki sheet. */
    val connectionNote: String,
    val topics: List<HealthTopic>
)

/**
 * Curated, offline education about infections, long-term conditions and
 * cancers that can affect the female reproductive system.
 *
 * Educational only: nothing here diagnoses, prescribes or replaces a
 * clinician. Wording stays plain, gentle and non-alarmist on purpose.
 */
object ReproductiveHealthConditions {

    val groups: List<HealthTopicGroup> = listOf(
        HealthTopicGroup(
            id = "infections",
            title = "Common infections",
            connectionNote = "Hormone shifts across the cycle can change vaginal pH and discharge, which is part of why some infections show up at certain points in the month.",
            topics = listOf(
                HealthTopic(
                    "Yeast infection (Candida)",
                    "An overgrowth of yeast that commonly causes itching, redness and thick white discharge. It is very common and usually not dangerous. See a clinician if it's your first time, keeps coming back, or comes with fever or pelvic pain."
                ),
                HealthTopic(
                    "Bacterial vaginosis (BV)",
                    "An imbalance in the bacteria that normally live in the vagina, often with a fishy smell and thin grey discharge. It is common and is not about poor hygiene. A clinician can confirm and treat it; untreated BV can make other infections more likely."
                ),
                HealthTopic(
                    "Urinary tract infection (UTI)",
                    "Burning when passing urine, going often, or a strong urge with little urine. Drink water and see a clinician. With fever, back pain or vomiting, seek care promptly because the infection can reach the kidneys."
                ),
                HealthTopic(
                    "Chlamydia and gonorrhea",
                    "Very common sexually transmitted infections that are often silent. When signs appear: unusual discharge, pelvic pain, spotting between periods or pain during sex. They are easy to treat once tested, and untreated they can lead to pelvic inflammatory disease and fertility problems."
                ),
                HealthTopic(
                    "Trichomoniasis",
                    "A parasite spread through sex that can cause yellow-green discharge, irritation and a strong smell. A clinician can test and treat it, and partners usually need treatment too."
                ),
                HealthTopic(
                    "Genital herpes (HSV)",
                    "A common virus that may start with tingling, then painful blisters or sores. It isn't curable, but outbreaks are manageable and medicine can shorten them. Mention it to a clinician early, especially the first outbreak."
                ),
                HealthTopic(
                    "HPV and genital warts",
                    "HPV is extremely common and usually clears on its own. Some types cause warts; others can, over many years, lead to cervical cancer. The HPV vaccine and regular screening (Pap/HPV tests) are the strongest protection."
                ),
                HealthTopic(
                    "Pelvic inflammatory disease (PID)",
                    "An infection spreading into the uterus, tubes or ovaries, often from untreated STIs. Signs: lower-belly pain, fever, pain during sex, unusual discharge. See a clinician promptly, since early treatment protects fertility."
                ),
                HealthTopic(
                    "Syphilis",
                    "A bacterial STI that can begin as a painless sore and later cause a rash, then more serious problems if untreated. A simple test can catch it at any stage, and antibiotics can cure it."
                )
            )
        ),
        HealthTopicGroup(
            id = "conditions",
            title = "Long-term conditions",
            connectionNote = "These conditions interact with your hormones and cycle, which is why symptoms often change across the month and can take time to recognize.",
            topics = listOf(
                HealthTopic(
                    "Endometriosis",
                    "Tissue similar to the uterine lining growing outside the uterus. It can cause severe cramps, pain during sex or bowel movements, and heavy periods. It is common and often takes years to be diagnosed. Ask a gynecologist if pain disrupts your life."
                ),
                HealthTopic(
                    "PCOS (polycystic ovary syndrome)",
                    "A hormonal pattern with irregular periods, and sometimes acne, extra hair growth or small ovarian cysts. It affects how often you ovulate and can affect fertility. A clinician can help manage it."
                ),
                HealthTopic(
                    "Uterine fibroids",
                    "Non-cancerous growths in the uterine wall. Very common: many cause no trouble, while others cause heavy bleeding, pressure or pain. Treatment is only needed when symptoms bother you."
                ),
                HealthTopic(
                    "Adenomyosis",
                    "Uterine lining grown into the muscle wall, often causing heavy, painful periods and a feeling of pressure. It is usually diagnosed with ultrasound or MRI."
                ),
                HealthTopic(
                    "Ovarian cysts",
                    "Fluid-filled sacs on an ovary. Most are harmless and go away on their own. Sudden severe one-sided pain with vomiting can mean a twisted cyst, which needs emergency care."
                ),
                HealthTopic(
                    "PMDD (premenstrual dysphoric disorder)",
                    "Severe mood shifts, irritability or despair in the days before a period that ease once it starts. It is more intense than PMS and is treatable, so it's worth telling a clinician."
                ),
                HealthTopic(
                    "Painful periods (dysmenorrhea)",
                    "Cramping that interrupts daily life. Some pain is normal, but pain that worsens over the years, doesn't respond to pain relief, or comes with heavy bleeding deserves a closer look (endometriosis, adenomyosis, fibroids)."
                ),
                HealthTopic(
                    "Heavy bleeding",
                    "Soaking a pad or tampon every hour, bleeding over seven days, or clots larger than a coin can point to fibroids, hormonal changes, thyroid issues or a bleeding disorder. Worth a check, especially with tiredness or dizziness."
                ),
                HealthTopic(
                    "Thyroid and hormone changes",
                    "The thyroid, prolactin and other hormones can shift cycle length, flow, or pause periods entirely. If your cycle changes a lot, a simple blood test can rule these out."
                )
            )
        ),
        HealthTopicGroup(
            id = "cancers",
            title = "Cancers & screening",
            connectionNote = "These can affect any part of the reproductive system, and many are hormone-related. Regular screening and knowing your normal are the best early protection.",
            topics = listOf(
                HealthTopic(
                    "Cervical cancer",
                    "Almost always linked to long-standing HPV. Early stages usually have no signs, which is why regular screening (Pap/HPV tests) matters. See a clinician for bleeding after sex or between periods."
                ),
                HealthTopic(
                    "Ovarian cancer",
                    "Early signs are often vague: bloating, feeling full quickly, or pelvic and back pressure that persists. There is no routine screening, so bring lasting symptoms to a clinician."
                ),
                HealthTopic(
                    "Uterine (endometrial) cancer",
                    "The most common gynecologic cancer. The key sign is unusual bleeding: between periods, after sex, or after menopause. It is often very treatable when found early."
                ),
                HealthTopic(
                    "Vulvar cancer",
                    "Rare. It often starts as a lump, sore, persistent itch or color change on the vulva. Anything that doesn't heal within a month deserves a clinician's look."
                ),
                HealthTopic(
                    "Breast cancer",
                    "Not part of the reproductive tract, but hormone-related. Know your normal: lumps, skin dimpling, nipple discharge or changes. Screening timing depends on your age and risk."
                )
            )
        ),
        HealthTopicGroup(
            id = "urgent",
            title = "When it's urgent",
            connectionNote = "Urgent signs can happen on any cycle day, so it's worth knowing them before you need them.",
            topics = listOf(
                HealthTopic(
                    "Sudden severe one-sided pelvic pain",
                    "Especially with vomiting, this can mean a twisted ovarian cyst or an ectopic pregnancy. Go to emergency care."
                ),
                HealthTopic(
                    "Heavy bleeding with faintness",
                    "Soaking a pad every hour for several hours, or feeling faint or dizzy, needs urgent care."
                ),
                HealthTopic(
                    "Fever with pelvic pain or foul discharge",
                    "This can be pelvic inflammatory disease. Seek care promptly."
                ),
                HealthTopic(
                    "Missed period, positive test, pain or bleeding",
                    "Together these can point to an ectopic pregnancy, which is an emergency."
                ),
                HealthTopic(
                    "A new lump or sore that won't heal",
                    "On the vulva, breast or anywhere else: if it persists beyond a month, ask a clinician."
                )
            )
        )
    )

    /**
     * The same library entries exposed as Cycle Wiki glossary terms, so the
     * wiki index and search cover conditions alongside hormones, phases,
     * anatomy and body processes. Built once and reused.
     */
    val glossaryTerms: List<GlossaryTerm> by lazy {
        groups.flatMap { group ->
            group.topics.map { topic ->
                GlossaryTerm(
                    id = "condition-${slug(topic.heading)}",
                    term = topic.heading,
                    aliases = parentheticalAlias(topic.heading)?.let(::listOf) ?: emptyList(),
                    category = "Condition",
                    simpleDefinition = topic.body,
                    cycleConnection = group.connectionNote
                )
            }
        }
    }

    private fun slug(text: String): String = text
        .lowercase()
        .replace(Regex("[^a-z0-9]+"), "-")
        .trim('-')

    /** "PCOS (polycystic ovary syndrome)" -> "polycystic ovary syndrome". */
    private fun parentheticalAlias(heading: String): String? =
        Regex("""\(([^)]+)\)""").find(heading)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotBlank() }
}
