package com.example.data.knowledge

import com.example.domain.model.CareRecommendation
import com.example.domain.model.CycleGoal
import com.example.domain.model.CyclePhase
import com.example.domain.model.HormoneQualitativeProfile
import com.example.domain.model.PhaseId
import com.example.domain.model.PhysiologicalState
import com.example.domain.model.SubPhaseId
import com.example.domain.model.SymptomCategory
import com.example.domain.model.SymptomEntry

/**
 * 100% offline-first physiological knowledge base transforming clinical endocrinology
 * and cycle-tracking guidance into warm, empathetic, validating insights.
 */
object PhysiologyKnowledgeBase {

    val allSymptoms: List<SymptomEntry> = listOf(
        // Menstrual Phase
        SymptomEntry(
            id = "cramps",
            symptom = "Uterine cramps & lower back ache",
            cause = "Prostaglandins trigger smooth muscle contractions in the uterus to help shed the endometrial lining.",
            warmExplanation = "Your uterus is doing real muscular work right now. Chemical messengers called prostaglandins signal gentle-to-strong waves of contraction so your body can release this cycle's lining.",
            category = SymptomCategory.PAIN_PHYSICAL,
            primaryPhases = listOf(PhaseId.MENSTRUAL),
            keywords = listOf("cramp", "cramps", "cramping", "back", "backache", "lower back", "ache", "pain", "pelvic", "uterus", "spasm"),
            selfCareTip = "Apply steady warmth to your lower belly or back—heat relaxes smooth muscle fibers and eases prostaglandin-driven tension."
        ),
        SymptomEntry(
            id = "period_bowels",
            symptom = "Frequent or loose bowel movements",
            cause = "Prostaglandins migrate to nearby bowel smooth muscle, temporarily speeding up digestion.",
            warmExplanation = "If your digestion suddenly feels much faster than usual, you are definitely not imagining it. Prostaglandins act locally and can gently nudge the nearby digestive tract to move faster too.",
            category = SymptomCategory.DIGESTION,
            primaryPhases = listOf(PhaseId.MENSTRUAL),
            keywords = listOf("bowel", "poop", "diarrhea", "loose", "stomach", "digestion", "gut", "tummy", "bathroom"),
            selfCareTip = "Sip warm ginger or peppermint tea and stick to gentle, warm, easily digestible meals while prostaglandins peak."
        ),
        SymptomEntry(
            id = "menstrual_fatigue",
            symptom = "Low energy & inward social battery",
            cause = "Estrogen and progesterone are at their lowest baseline while the body expends energy shedding tissue.",
            warmExplanation = "Wanting quiet, cozy spaces right now is your biology asking for recovery. Both estrogen and progesterone are at their calmest baseline while your body actively renews its uterine lining.",
            category = SymptomCategory.ENERGY_SLEEP,
            primaryPhases = listOf(PhaseId.MENSTRUAL),
            keywords = listOf("fatigue", "tired", "exhausted", "sleepy", "low energy", "social battery", "drained", "sluggish", "nap"),
            selfCareTip = "Give yourself permission to protect your quiet time, sleep a little earlier, and pair iron-rich foods with vitamin C."
        ),

        // Follicular Phase
        SymptomEntry(
            id = "rising_focus",
            symptom = "Higher energy, optimism & mental sharpness",
            cause = "Rising estradiol boosts serotonin and dopamine receptors in the brain, improving mood and verbal fluency.",
            warmExplanation = "That fresh burst of clarity and motivation has a real hormonal tailwind: climbing estradiol amplifies dopamine and serotonin signaling, making focus and creative problem-solving feel noticeably smoother.",
            category = SymptomCategory.MOOD_COGNITION,
            primaryPhases = listOf(PhaseId.FOLLICULAR),
            keywords = listOf("energy", "focus", "sharp", "motivated", "optimism", "happy", "clear mind", "productive", "clarity", "brain"),
            selfCareTip = "Channel this natural momentum into deeper creative projects, challenging workouts, or conversations you've been wanting to tackle."
        ),
        SymptomEntry(
            id = "clear_skin",
            symptom = "Clearer, hydrated skin",
            cause = "Rising estrogen stimulates collagen production and improves skin barrier hydration.",
            warmExplanation = "Your skin often looks calmer and brighter here because rising estrogen supports collagen and helps your moisture barrier hold onto hydration while oil production stays balanced.",
            category = SymptomCategory.SKIN_FLUID,
            primaryPhases = listOf(PhaseId.FOLLICULAR),
            keywords = listOf("skin", "glow", "clear skin", "hydrated", "complexion", "acne"),
            selfCareTip = "Keep skincare simple and gentle to support your naturally resilient barrier."
        ),
        SymptomEntry(
            id = "creamy_mucus",
            symptom = "Creamy or sticky white cervical fluid",
            cause = "Rising estrogen signals cervical glands to start producing protective fluid.",
            warmExplanation = "Seeing white or creamy discharge is a completely normal sign that your body's estrogen is waking up and preparing your reproductive tract for the middle of your cycle.",
            category = SymptomCategory.SKIN_FLUID,
            primaryPhases = listOf(PhaseId.FOLLICULAR),
            keywords = listOf("mucus", "discharge", "cervical fluid", "creamy", "sticky", "white"),
            selfCareTip = "Notice how texture shifts gradually over the coming days—it's one of your body's clearest real-time hormone signals."
        ),

        // Ovulatory Phase
        SymptomEntry(
            id = "eggwhite_mucus",
            symptom = "Clear, slippery, stretchy cervical fluid",
            cause = "Peak estrogen creates fertile, alkaline fluid designed to protect and nourish sperm.",
            warmExplanation = "Clear, stretchy, egg-white-like fluid means estradiol is right around its peak. Your body is naturally creating a supportive, nourishing environment around ovulation.",
            category = SymptomCategory.SKIN_FLUID,
            primaryPhases = listOf(PhaseId.OVULATORY),
            keywords = listOf("egg white", "eggwhite", "slippery", "stretchy", "wet", "fertile", "discharge", "mucus", "fluid"),
            selfCareTip = "Stay well hydrated so your cervical fluid and energy levels stay comfortably supported."
        ),
        SymptomEntry(
            id = "high_libido",
            symptom = "Peak confidence, sociability & libido",
            cause = "Combined surge of estradiol and testosterone heightens outward energy and desire.",
            warmExplanation = "Feeling magnetic, expressive, or more interested in intimacy right now is classic mid-cycle physiology—estradiol and a brief testosterone peak team up to boost confidence, oxytocin sensitivity, and desire.",
            category = SymptomCategory.MOOD_COGNITION,
            primaryPhases = listOf(PhaseId.OVULATORY),
            keywords = listOf("libido", "sex drive", "desire", "confident", "confidence", "social", "flirty", "romantic", "horny"),
            selfCareTip = "Lean into connection, social plans, or a celebratory strength session—just remember to warm up joints well since estrogen softens ligaments."
        ),
        SymptomEntry(
            id = "mittelschmerz",
            symptom = "Mild one-sided lower pelvic twinge",
            cause = "A mature follicle rupturing on the ovary to release an egg (Mittelschmerz).",
            warmExplanation = "A brief, localized ache or twinge on just one side of your lower belly can happen right as the ovary releases an egg. It usually settles within a few hours to a day.",
            category = SymptomCategory.PAIN_PHYSICAL,
            primaryPhases = listOf(PhaseId.OVULATORY),
            keywords = listOf("twinge", "ovary", "one sided", "one-sided", "ovulation pain", "mittelschmerz", "pinch", "pelvic"),
            selfCareTip = "A warm compress and gentle movement help ease brief ovulatory sensitivity. Seek medical care if pain becomes severe or persistent."
        ),
        SymptomEntry(
            id = "midcycle_sniffle",
            symptom = "Slight immune dip",
            cause = "The immune system temporarily dials back slightly around ovulation to support potential fertilization.",
            warmExplanation = "Feeling slightly run-down, scratchy-throated, or allergy-prone mid-cycle can happen because your immune system intentionally softens its response for a brief window around ovulation.",
            category = SymptomCategory.PAIN_PHYSICAL,
            primaryPhases = listOf(PhaseId.OVULATORY),
            keywords = listOf("sniffle", "immune", "allergy", "cold", "scratchy", "run down", "congestion", "headache"),
            selfCareTip = "Load up on colorful antioxidant-rich berries, leafy greens, and water to gently back up your immune defenses."
        ),

        // Luteal Phase
        SymptomEntry(
            id = "cravings_hunger",
            symptom = "Increased appetite & carb/sugar cravings",
            cause = "Resting metabolism burns ~100-300 extra calories/day while lower insulin sensitivity causes sharper blood sugar dips.",
            warmExplanation = "Needing more food—especially cozy carbs or chocolate—is not a lack of willpower. Your body is genuinely burning roughly 100–300 extra calories per day while progesterone shifts insulin sensitivity, making blood sugar dip faster.",
            category = SymptomCategory.METABOLISM,
            primaryPhases = listOf(PhaseId.LUTEAL),
            keywords = listOf("craving", "cravings", "hungry", "hunger", "appetite", "sugar", "chocolate", "carbs", "snacks", "eat"),
            selfCareTip = "Honor the extra hunger! Pair complex carbs (oats, sweet potato, dark chocolate) with protein and healthy fat to keep blood sugar steady."
        ),
        SymptomEntry(
            id = "luteal_bloating",
            symptom = "Bloating & slower digestion/constipation",
            cause = "High progesterone relaxes smooth muscle tissue, slowing down the digestive tract.",
            warmExplanation = "Feeling puffy or backed up after ovulation is progesterone's smooth-muscle-relaxing effect at work. It calms the uterus—and slows the neighboring gut down right along with it.",
            category = SymptomCategory.DIGESTION,
            primaryPhases = listOf(PhaseId.LUTEAL),
            keywords = listOf("bloat", "bloating", "bloated", "constipation", "constipated", "gas", "full", "slow digestion", "puffy"),
            selfCareTip = "Favor potassium-rich foods (banana, avocado), warm water, gentle walks after meals, and steady fiber without sudden heavy raw salads."
        ),
        SymptomEntry(
            id = "breast_tenderness",
            symptom = "Breast tenderness & water retention",
            cause = "Progesterone enlarges mammary ducts while aldosterone increases temporary fluid retention.",
            warmExplanation = "Sore, heavier breasts and slightly snug rings are caused by progesterone preparing breast tissue alongside aldosterone holding onto a bit more fluid—both will release naturally once your period begins.",
            category = SymptomCategory.SKIN_FLUID,
            primaryPhases = listOf(PhaseId.LUTEAL),
            keywords = listOf("breast", "boobs", "chest", "tender", "tenderness", "sore", "swollen", "water retention", "heavy"),
            selfCareTip = "Switch to a soft, supportive bralette, ease up on excess sodium, and boost magnesium and potassium."
        ),
        SymptomEntry(
            id = "pms_mood_sleep",
            symptom = "Late-phase irritability, anxiety, or vivid dreams",
            cause = "Rapid drops in progesterone and estrogen reduce calming GABA and serotonin; higher body temp disrupts deep REM sleep.",
            warmExplanation = "If small things suddenly feel louder or your nights feel restless and dream-heavy, be gentle with yourself. Falling progesterone temporarily withdraws calming GABA support while falling estrogen dips serotonin—and your +0.4°C warmer body temp fragments deep sleep.",
            category = SymptomCategory.MOOD_COGNITION,
            primaryPhases = listOf(PhaseId.LUTEAL),
            keywords = listOf("pms", "irritable", "irritability", "anxiety", "anxious", "mood", "sad", "cry", "emotional", "dream", "dreams", "insomnia", "sleep", "overwhelmed", "restless", "headache"),
            selfCareTip = "Lower your bedroom temperature, protect your evening wind-down from heavy stimulation, and lean on comforting magnesium-rich snacks."
        )
    )

    val phases: Map<PhaseId, CyclePhase> = mapOf(
        PhaseId.MENSTRUAL to CyclePhase(
            id = PhaseId.MENSTRUAL,
            name = "Menstrual Phase",
            hormones = HormoneQualitativeProfile(
                estrogen = "Lowest baseline",
                progesterone = "Lowest baseline",
                lh = "Low",
                fsh = "Rising slightly",
                prostaglandins = "High early phase"
            ),
            physiologicalState = PhysiologicalState(
                basalBodyTempShiftC = 0.0,
                metabolismKcalShift = 0,
                insulinSensitivity = "Normalizing",
                primaryNeurotransmitters = listOf("Low serotonin", "Rising dopamine late phase")
            ),
            commonSymptoms = allSymptoms.filter { PhaseId.MENSTRUAL in it.primaryPhases },
            careAndLifestyle = CareRecommendation(
                nutrition = listOf(
                    "Iron-rich foods (spinach, lentils, red meat) to replenish stores",
                    "Magnesium (dark chocolate, pumpkin seeds) to soothe muscle tension",
                    "Omega-3s (salmon, chia, walnuts) to calm inflammatory prostaglandins",
                    "Warm herbal teas like ginger or chamomile for gut & uterine comfort"
                ),
                movement = listOf(
                    "Prioritize rest and unhurried sleep",
                    "Gentle outdoor walking for fresh air without strain",
                    "Light stretching or restorative floor yoga"
                ),
                partnerTips = listOf(
                    "Prepare a warm heating pad before she has to ask",
                    "Keep plans cozy, flexible, and low-key",
                    "Bring warm comfort food or herbal tea unprompted"
                )
            )
        ),
        PhaseId.FOLLICULAR to CyclePhase(
            id = PhaseId.FOLLICULAR,
            name = "Follicular Phase",
            hormones = HormoneQualitativeProfile(
                estrogen = "Rising steeply",
                progesterone = "Low",
                lh = "Low, then beginning to rise",
                fsh = "Moderate, peaking mid-phase"
            ),
            physiologicalState = PhysiologicalState(
                basalBodyTempShiftC = -0.1,
                metabolismKcalShift = 0,
                insulinSensitivity = "High",
                primaryNeurotransmitters = listOf("Rising serotonin", "High dopamine")
            ),
            commonSymptoms = allSymptoms.filter { PhaseId.FOLLICULAR in it.primaryPhases },
            careAndLifestyle = CareRecommendation(
                nutrition = listOf(
                    "Lean proteins to fuel muscle recovery and neurotransmitter synthesis",
                    "Vibrant complex carbohydrates (quinoa, berries, oats) matched to higher insulin sensitivity",
                    "Fermented foods (yogurt, kimchi, kefir) to support healthy estrogen metabolism"
                ),
                movement = listOf(
                    "High-intensity workouts (HIIT) feel fresher and recover faster",
                    "Progressive strength training",
                    "Upbeat cardio and endurance sessions"
                ),
                partnerTips = listOf(
                    "Great window for active dates, exploring new places, or brainstorming big plans together"
                )
            )
        ),
        PhaseId.OVULATORY to CyclePhase(
            id = PhaseId.OVULATORY,
            name = "Ovulatory Phase",
            hormones = HormoneQualitativeProfile(
                estrogen = "Peak, then brief post-ovulation dip",
                progesterone = "Starting to rise",
                lh = "Sharp ovulatory surge",
                fsh = "Secondary mid-cycle bump",
                testosterone = "Brief mid-cycle peak"
            ),
            physiologicalState = PhysiologicalState(
                basalBodyTempShiftC = 0.2,
                metabolismKcalShift = 50,
                insulinSensitivity = "Moderate",
                primaryNeurotransmitters = listOf("Peak dopamine", "Peak oxytocin sensitivity")
            ),
            commonSymptoms = allSymptoms.filter { PhaseId.OVULATORY in it.primaryPhases },
            careAndLifestyle = CareRecommendation(
                nutrition = listOf(
                    "Antioxidant-rich berries and colorful produce",
                    "Cruciferous vegetables (broccoli, kale, Brussels sprouts) to support estrogen clearance",
                    "Light whole grains and steady hydration"
                ),
                movement = listOf(
                    "Ideal window for peak strength or personal-best attempts",
                    "Take extra time warming up joints (high estrogen increases ligament elasticity)"
                ),
                partnerTips = listOf(
                    "Social and romantic energy is naturally high—ideal for quality connection time and date nights"
                )
            )
        ),
        PhaseId.LUTEAL to CyclePhase(
            id = PhaseId.LUTEAL,
            name = "Luteal Phase",
            hormones = HormoneQualitativeProfile(
                estrogen = "Secondary mid-phase rise, then drop",
                progesterone = "High peak, then sharp drop",
                lh = "Low baseline",
                fsh = "Low baseline"
            ),
            physiologicalState = PhysiologicalState(
                basalBodyTempShiftC = 0.4,
                metabolismKcalShift = 200,
                insulinSensitivity = "Lower",
                primaryNeurotransmitters = listOf("High GABA early", "Dropping serotonin late")
            ),
            commonSymptoms = allSymptoms.filter { PhaseId.LUTEAL in it.primaryPhases },
            careAndLifestyle = CareRecommendation(
                nutrition = listOf(
                    "Complex carbs paired with protein and healthy fat to steady sharper blood sugar dips",
                    "Dark chocolate (70%+) for bioavailable magnesium and mood warmth",
                    "Potassium-rich foods (bananas, avocados, coconut water) to ease fluid retention"
                ),
                movement = listOf(
                    "Moderate strength training with generous rest between sets",
                    "Pilates or low-impact barre for core stability without stress spikes",
                    "Steady-state walking to ease bloating and support mood"
                ),
                partnerTips = listOf(
                    "Validate feelings with warm presence rather than rushing into fix-it mode",
                    "Keep favorite nourishing snacks stocked at home",
                    "Protect calm evening wind-down time and encourage extra sleep"
                )
            )
        )
    )

    fun getPhase(phaseId: PhaseId): CyclePhase = phases.getValue(phaseId)

    fun warmHeroPhrase(
        subPhaseId: SubPhaseId,
        cycleDay: Int,
        periodDuration: Int,
        onHormonalBirthControl: Boolean
    ): String {
        if (onHormonalBirthControl) {
            return if (cycleDay <= periodDuration) "Bleed window" else "Steady hormonal rhythm"
        }
        return when (subPhaseId) {
            SubPhaseId.MENSTRUAL_EARLY -> "Rest & gentle renewal"
            SubPhaseId.MENSTRUAL_LATE -> "Turning toward renewal"
            SubPhaseId.FOLLICULAR_EARLY -> "Fresh clarity & light"
            SubPhaseId.FOLLICULAR_LATE -> "Rising energy & clarity"
            SubPhaseId.OVULATORY_PEAK -> "Peak energy & glow"
            SubPhaseId.LUTEAL_EARLY -> "Grounded & steady calm"
            SubPhaseId.LUTEAL_LATE_PMS -> "Winding down gently"
        }
    }

    fun headlineFor(subPhaseId: SubPhaseId): String = when (subPhaseId) {
        SubPhaseId.MENSTRUAL_EARLY -> "Soft Landing & Deep Rest"
        SubPhaseId.MENSTRUAL_LATE -> "Turning the Corner Toward Renewal"
        SubPhaseId.FOLLICULAR_EARLY -> "Fresh Clarity & Gentle Momentum"
        SubPhaseId.FOLLICULAR_LATE -> "Rising Energy & Radiant Focus"
        SubPhaseId.OVULATORY_PEAK -> "Peak Glow, Connection & Vitality"
        SubPhaseId.LUTEAL_EARLY -> "Grounded Warmth & Steady Rhythm"
        SubPhaseId.LUTEAL_LATE_PMS -> "Tender Edges & Extra Nourishment"
    }

    fun warmSummaryFor(subPhaseId: SubPhaseId, cycleDay: Int, predictedOvulationDay: Int): String = when (subPhaseId) {
        SubPhaseId.MENSTRUAL_EARLY ->
            "On Day $cycleDay, estrogen and progesterone are resting at their quietest baseline while prostaglandins help release your uterine lining. Slowing down today isn't laziness—it's honoring real physical work happening inside."
        SubPhaseId.MENSTRUAL_LATE ->
            "By Day $cycleDay, prostaglandins are tapering off and FSH is gently nudging a fresh cohort of follicles to grow. You may notice cramps easing and a subtle lift in mental fog."
        SubPhaseId.FOLLICULAR_EARLY ->
            "On Day $cycleDay, estradiol is beginning its upward climb while insulin sensitivity is high. Your brain welcomes extra dopamine and serotonin signaling, making focus and fresh routines feel lighter."
        SubPhaseId.FOLLICULAR_LATE ->
            "Now on Day $cycleDay, estradiol is rising steeply as your body builds toward ovulation around Day $predictedOvulationDay. Skin hydration, physical stamina, and social ease tend to feel noticeably brighter."
        SubPhaseId.OVULATORY_PEAK ->
            "You're in your 3-day Ovulatory Window around Day $predictedOvulationDay. A sharp LH surge alongside peak estradiol and testosterone often brings outward energy, confidence, and fertile cervical fluid."
        SubPhaseId.LUTEAL_EARLY ->
            "Post-ovulation on Day $cycleDay, progesterone takes the lead—raising your basal body temperature and activating calming GABA pathways. Digestion slows slightly and resting metabolism climbs, so steady, satisfying meals feel extra grounding."
        SubPhaseId.LUTEAL_LATE_PMS ->
            "In your late Luteal PMS sensitivity window (Day $cycleDay), both progesterone and estrogen are stepping down quickly. Cravings, tender breasts, heightened emotions, or lighter sleep are deeply real biological responses—meet yourself with extra warmth and zero guilt."
    }

    /**
     * Provides phase-aware reverse matching explanations even when a symptom is more iconic
     * in another phase (e.g., logging "fatigue" during Late Luteal vs Menstrual).
     */
    fun contextualizeSymptom(symptom: SymptomEntry, subPhaseId: SubPhaseId): String {
        val currentPhase = subPhaseId.parentPhase
        if (currentPhase in symptom.primaryPhases) {
            return when (subPhaseId) {
                SubPhaseId.MENSTRUAL_LATE if symptom.id == "cramps" ->
                    "In the later days of your period, prostaglandin levels are gradually receding—mild lingering achiness is normal and should keep softening."
                SubPhaseId.LUTEAL_EARLY if symptom.id == "pms_mood_sleep" ->
                    "Early in the luteal phase, progesterone is still climbing, so your elevated body temperature (+0.4°C) is the most likely reason sleep feels warmer or more vivid right now."
                else -> symptom.warmExplanation
            }
        }

        // Cross-phase tailored biological context
        return when (symptom.id) {
            "menstrual_fatigue" -> when (currentPhase) {
                PhaseId.LUTEAL ->
                    "Even before bleeding starts, late-luteal drops in progesterone and serotonin—plus a +0.4°C warmer core temperature that fragments deep REM sleep—commonly create real fatigue."
                PhaseId.OVULATORY ->
                    "A brief energy dip mid-cycle can happen right after the sharp estrogen peak and slight temporary immune dial-back around ovulation."
                PhaseId.FOLLICULAR ->
                    "Fatigue during the follicular phase isn't typical of rising estrogen alone; it can reflect lingering iron recovery after your period, poor sleep, or under-fueling."
                PhaseId.MENSTRUAL -> symptom.warmExplanation
            }
            "luteal_bloating" -> when (currentPhase) {
                PhaseId.MENSTRUAL ->
                    "Early-period bloating often lingers from late-luteal fluid shifts while prostaglandins simultaneously irritate and stir up the lower gut."
                PhaseId.OVULATORY ->
                    "Mid-cycle bloating can stem from peak estrogen's brief fluid retention and localized pelvic fullness around the maturing follicle."
                else ->
                    "Bloating outside the luteal window is less progesterone-driven and more often linked to hydration shifts, meal timing, or post-period gut adjustment."
            }
            "cravings_hunger" -> when (currentPhase) {
                PhaseId.MENSTRUAL ->
                    "During your period, your body is replenishing iron and energy after shedding—craving warm comfort food or dark chocolate (magnesium!) is your body asking for nourishment."
                PhaseId.OVULATORY ->
                    "A subtle +50 kcal metabolic nudge and active mid-cycle energy can increase appetite slightly around ovulation."
                else ->
                    "Rising energy needs or blood-sugar spacing between meals can spark cravings even while insulin sensitivity is higher."
            }
            "cramps" -> when (currentPhase) {
                PhaseId.OVULATORY ->
                    "Cramping or a one-sided twinge mid-cycle is often Mittelschmerz—a brief sensation as a mature follicle releases an egg—rather than menstrual prostaglandins."
                PhaseId.LUTEAL ->
                    "Mild premenstrual cramping in the late luteal window happens as falling progesterone begins allowing early prostaglandin release ahead of your period."
                else ->
                    "Pelvic achiness outside menstruation or ovulation isn't driven by shedding prostaglandins; gentle heat helps, and persistent pain is worth noting for a clinician."
            }
            "pms_mood_sleep" -> when (currentPhase) {
                PhaseId.MENSTRUAL ->
                    "Mood sensitivity during your period reflects estrogen and progesterone sitting at their lowest baseline before serotonin begins climbing again in a few days."
                PhaseId.OVULATORY ->
                    "Around ovulation, rapid hormone shifts—especially the sharp rise and brief dip of estradiol—can occasionally cause a fleeting wave of emotional sensitivity."
                else ->
                    "Emotional sensitivity during the follicular phase isn't driven by luteal progesterone withdrawal—check in on sleep, stress load, and nourishment."
            }
            else ->
                "${symptom.warmExplanation} (Note: This pattern is most classic in the ${symptom.primaryPhases.joinToString { it.shortLabel }} phase, though individual bodies vary day to day.)"
        }
    }

    fun goalFocusNoteFor(
        goal: CycleGoal,
        subPhaseId: SubPhaseId,
        cycleDay: Int,
        onHormonalBirthControl: Boolean
    ): String {
        if (onHormonalBirthControl) {
            return when (goal) {
                CycleGoal.UNDERSTANDING_BODY ->
                    "Hormonal BC keeps endogenous estrogen and progesterone flat, preventing natural ovulation surges while maintaining steady daily support."
                CycleGoal.MOOD_AND_ENERGY ->
                    "Mood and energy shifts on hormonal BC often stem from steady exogenous progestin rather than natural luteal progesterone drops—track sleep and stress patterns."
                CycleGoal.CRAMPS_AND_PMS ->
                    "During your bleed window (Day $cycleDay), withdrawal bleeding can still trigger mild prostaglandins—warmth and magnesium remain helpful."
                CycleGoal.FITNESS_AND_NUTRITION ->
                    "Without natural mid-cycle estrogen spikes, training recovery tends to stay more consistent week to week—focus on steady protein and hydration."
            }
        }

        val phase = subPhaseId.parentPhase
        return when (goal) {
            CycleGoal.UNDERSTANDING_BODY -> when (phase) {
                PhaseId.MENSTRUAL -> "Whole-Body Cue: Estrogen and progesterone sit at baseline while your uterus sheds—rest supports healthy renewal."
                PhaseId.FOLLICULAR -> "Whole-Body Cue: Climbing estradiol supports collagen, cervical gland prep, and brighter neural energy."
                PhaseId.OVULATORY -> "Whole-Body Cue: The released egg survives about 12–24 hours — that short window is when fertilization can occur."
                PhaseId.LUTEAL -> "Whole-Body Cue: Progesterone elevates body temperature (+0.4°C) and slows digestion before stepping down."
            }
            CycleGoal.MOOD_AND_ENERGY -> when (subPhaseId) {
                SubPhaseId.MENSTRUAL_EARLY, SubPhaseId.MENSTRUAL_LATE ->
                    "Mood & Energy Focus: Low baseline hormones invite an inward social battery; dopamine begins lifting late in your period."
                SubPhaseId.FOLLICULAR_EARLY, SubPhaseId.FOLLICULAR_LATE ->
                    "Mood & Energy Focus: Rising estradiol amplifies dopamine and serotonin receptors—ideal for deep focus and upbeat plans."
                SubPhaseId.OVULATORY_PEAK ->
                    "Mood & Energy Focus: Peak dopamine and oxytocin sensitivity bring natural confidence, verbal ease, and social warmth."
                SubPhaseId.LUTEAL_EARLY ->
                    "Mood & Energy Focus: Rising progesterone boosts calming GABA pathways—lean into steady, unhurried routines."
                SubPhaseId.LUTEAL_LATE_PMS ->
                    "Mood & Energy Focus: Rapid drops in GABA-supporting progesterone and serotonin—plus warmer sleep—can heighten sensitivity; protect bedtime."
            }
            CycleGoal.CRAMPS_AND_PMS -> when (subPhaseId) {
                SubPhaseId.MENSTRUAL_EARLY, SubPhaseId.MENSTRUAL_LATE ->
                    "Comfort & PMS Focus: Prostaglandins drive uterine cramps and faster bowels early on; apply heat and favor omega-3s + ginger."
                SubPhaseId.FOLLICULAR_EARLY, SubPhaseId.FOLLICULAR_LATE ->
                    "Comfort & PMS Focus: Prostaglandins and fluid retention have cleared—enjoy your lowest-inflammation window."
                SubPhaseId.OVULATORY_PEAK ->
                    "Comfort & PMS Focus: Watch for brief one-sided pelvic twinges (Mittelschmerz) as the mature follicle releases."
                SubPhaseId.LUTEAL_EARLY ->
                    "Comfort & PMS Focus: Progesterone slows gut motility—support digestion early with potassium, warm water, and gentle walks."
                SubPhaseId.LUTEAL_LATE_PMS ->
                    "Comfort & PMS Focus: Peak PMS sensitivity window—pair magnesium (dark chocolate) and steady meals to soften bloating, tenderness, and mood dips."
            }
            CycleGoal.FITNESS_AND_NUTRITION -> when (phase) {
                PhaseId.MENSTRUAL ->
                    "Fuel & Movement Focus: Replenish iron + vitamin C and keep movement restorative (walking, gentle stretching)."
                PhaseId.FOLLICULAR ->
                    "Fuel & Movement Focus: High insulin sensitivity means your body uses complex carbs efficiently—great window for HIIT and progressive strength."
                PhaseId.OVULATORY ->
                    "Fuel & Movement Focus: Peak strength & PR energy! Warm up joints carefully because peak estrogen increases ligament laxity."
                PhaseId.LUTEAL ->
                    "Fuel & Movement Focus: Resting metabolism burns ~200 extra kcal/day with lower insulin sensitivity—pair complex carbs with protein/fat and favor Pilates or moderate lifting."
            }
        }
    }

    fun hormonalBcSummary(cycleDay: Int, periodDuration: Int): Pair<String, String> {
        return if (cycleDay <= periodDuration) {
            "Steady Support · Bleed Window" to
                "On Day $cycleDay (Hormonal BC mode), your body is in its expected bleed/placebo window. Hormonal birth control suppresses natural ovulation and keeps endogenous estradiol and progesterone flat."
        } else {
            "Suppressed Steady State" to
                "On Day $cycleDay (Hormonal BC mode), active hormones hold natural estrogen, progesterone, and LH steady—so no natural ovulation surge or fertile window is predicted."
        }
    }

    /**
     * Warm, jargon-free 2-sentence daily summary written like a caring friend for the minimalist Home screen.
     */
    fun friendSummaryFor(
        subPhaseId: SubPhaseId,
        periodDuration: Int,
        cycleDay: Int,
        onHormonalBirthControl: Boolean
    ): String {
        if (onHormonalBirthControl) {
            return if (cycleDay <= periodDuration) {
                "Your body is taking a gentle pause during your bleed days right now. Keep things cozy, stay hydrated, and give yourself extra softness today."
            } else {
                "Your rhythm is holding steady and balanced today without big ups and downs. Move at whatever pace feels kindest to your body."
            }
        }
        return when (subPhaseId) {
            SubPhaseId.MENSTRUAL_EARLY ->
                "Your body is working hard behind the scenes today, so it's completely natural to crave cozy blankets and quiet. Take things slow and let yourself rest without guilt."
            SubPhaseId.MENSTRUAL_LATE ->
                "You're gently turning a corner as the heavier part of your period winds down. A little extra warmth and nourishment will help your energy trickle back in."
            SubPhaseId.FOLLICULAR_EARLY ->
                "A fresh wave of lightness is starting to settle in after your period. Today is a gentle, easy day to follow whatever sparks your curiosity."
            SubPhaseId.FOLLICULAR_LATE ->
                "Your energy and focus are naturally lifting right now, making everything feel a bit brighter. Enjoy the extra pep, and remember there's still no rush."
            SubPhaseId.OVULATORY_PEAK ->
                "You're right in your brightest window of the month, when connection and confidence often come easiest. Soak up the warmth and do something that feels good to you."
            SubPhaseId.LUTEAL_EARLY ->
                "Things are shifting into a calmer, steadier gear as your body focuses inward. Cozy meals and unhurried routines will feel especially grounding today."
            SubPhaseId.LUTEAL_LATE_PMS ->
                "Your body is working overtime right before your next period, so extra hunger, tender feelings, or sleepiness make total sense. Be extra gentle with yourself—you deserve the softness."
        }
    }

    /**
     * Strictly 1-sentence, reassuring, jargon-free explanation shown when tapping a mood/symptom chip.
     */
    fun reassuringMoodExplanation(
        chip: com.example.domain.model.QuickMoodChip,
        phaseId: PhaseId,
        onHormonalBirthControl: Boolean
    ): String {
        if (onHormonalBirthControl) {
            return when (chip) {
                com.example.domain.model.QuickMoodChip.TIRED ->
                    "Even on steady birth control, everyday sleep, stress, or your bleed week can leave you needing extra rest—listen to that gentle cue."
                com.example.domain.model.QuickMoodChip.CRAMPS ->
                    "Mild cramping can still pop up around your bleed days as your womb gently clears, and a warm heating pad can help soothe it right away."
                com.example.domain.model.QuickMoodChip.BLOATED ->
                    "A little puffiness is completely normal as fluid shifts day to day, and gentle movement or warm tea usually helps it settle."
                com.example.domain.model.QuickMoodChip.SENSITIVE ->
                    "Feeling a bit tender today doesn't mean anything is wrong—give yourself some breathing room and kind company."
                com.example.domain.model.QuickMoodChip.ENERGIZED ->
                    "That steady spark of energy is yours to enjoy—lean into whatever feels uplifting without overdoing it."
            }
        }
        return when (chip) {
            com.example.domain.model.QuickMoodChip.TIRED -> when (phaseId) {
                PhaseId.MENSTRUAL -> "Feeling sleepy right now is your body asking for quiet recovery while it renews itself during your period."
                PhaseId.LUTEAL -> "Your body is burning extra energy behind the scenes and sleeping warmer right now, so needing an early night makes total sense."
                else -> "Feeling tired mid-cycle is a gentle reminder to pause, hydrate, and catch up on rest without judging yourself."
            }
            com.example.domain.model.QuickMoodChip.CRAMPS -> when (phaseId) {
                PhaseId.MENSTRUAL -> "Those aches come from gentle muscle waves helping your period flow smoothly, and warmth on your belly can bring quick relief."
                PhaseId.OVULATORY -> "A mild one-sided twinge mid-cycle is very common right around egg release and usually settles softly on its own."
                else -> "A little pre-period or mid-cycle tightness can happen as your body prepares to shift gears—take it easy with a warm cup of tea."
            }
            com.example.domain.model.QuickMoodChip.BLOATED -> when (phaseId) {
                PhaseId.LUTEAL -> "Digestion naturally slows down a bit before your period, so feeling fuller or puffy right now is completely normal and temporary."
                else -> "Holding onto a little extra water is just your body's natural rhythm shifting and will ease up gently on its own."
            }
            com.example.domain.model.QuickMoodChip.SENSITIVE -> when (phaseId) {
                PhaseId.LUTEAL -> "Your feelings can feel closer to the surface right before your period, so treat yourself with the same kindness you'd give a close friend."
                PhaseId.MENSTRUAL -> "Everything is at a quiet low tide right now, which makes wanting comfort and soft boundaries completely healthy."
                else -> "Having a tender heart day can happen in any phase—nothing is wrong with you, and it's okay to take things slowly."
            }
            com.example.domain.model.QuickMoodChip.ENERGIZED -> when (phaseId) {
                PhaseId.FOLLICULAR, PhaseId.OVULATORY -> "Your natural lift right now is real—enjoy the brighter mood and follow what excites you today."
                else -> "Even in quieter parts of your cycle, good sleep and nourishment can spark a lovely burst of steady energy."
            }
        }
    }
}
