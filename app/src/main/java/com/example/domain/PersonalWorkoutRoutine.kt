package com.example.domain

/**
 * Biomechanical illustration category rendered via accurate vector Canvas diagrams
 * in ExerciseFormIllustration.kt (never misleading AI-generated exercise photos).
 */
enum class ExerciseDiagramType {
    BENCH_PRESS,
    SHOULDER_PRESS,
    DIPS_PUSHUP,
    PULL_UP_LAT,
    CABLE_ROW,
    BICEP_CURL,
    SQUAT_LUNGE,
    ROMANIAN_DEADLIFT,
    CALF_RAISE,
    CORE_FLOOR,
    PLANK_CLIMBER,
    BURPEE_JUMP,
    CARDIO_RUN,
    STRETCH_RECOVERY
}

data class PrescribedExercise(
    val id: String,
    val name: String,
    val sets: Int,
    val repsDisplay: String,
    val defaultWeightLabel: String,
    val defaultNumericWeightKg: Double,
    val restSeconds: Int,
    val musclesTargeted: String,
    val startingPosition: String,
    val stepByStep: List<String>,
    val correctTechnique: String,
    val commonMistakes: String,
    val diagramType: ExerciseDiagramType,
    val isTimedOrCardio: Boolean = false
)

data class WeeklyWorkoutDay(
    val dayOfWeek: Int, // 1 = Monday .. 7 = Sunday
    val dayName: String,
    val splitTitle: String,
    val muscleFocus: String,
    val workoutFocus: WorkoutFocus,
    val estimatedMinutes: Int,
    val isRecoveryDay: Boolean = false,
    val safetyTip: String,
    val exercises: List<PrescribedExercise>
)

/**
 * Phase 2 — User's exact 7-day personal workout schedule (Monday through Sunday)
 * with beginner-friendly form instructions for every single exercise.
 */
object PersonalWorkoutRoutine {

    val weeklySchedule: List<WeeklyWorkoutDay> = listOf(
        // MONDAY — PUSH (Chest, Shoulders, Triceps)
        WeeklyWorkoutDay(
            dayOfWeek = 1,
            dayName = "Monday",
            splitTitle = "Push",
            muscleFocus = "Chest, Shoulders, Triceps",
            workoutFocus = WorkoutFocus.UPPER_PUSH,
            estimatedMinutes = 50,
            safetyTip = "Warm up shoulders and rotator cuffs for 5 minutes before pressing. Use a spotter or safety pins on barbell bench press.",
            exercises = listOf(
                PrescribedExercise(
                    id = "mon_bench_press",
                    name = "Bench Press",
                    sets = 4,
                    repsDisplay = "10 reps",
                    defaultWeightLabel = "20–30 kg",
                    defaultNumericWeightKg = 25.0,
                    restSeconds = 90,
                    musclesTargeted = "Chest (Pectoralis Major), Front Shoulders, Triceps",
                    startingPosition = "Lie flat on the bench with eyes under the bar, feet planted firmly on the floor, shoulder blades gently squeezed together, and hands slightly wider than shoulder width.",
                    stepByStep = listOf(
                        "Unrack the bar straight over your chest with wrists stacked directly above your elbows.",
                        "Inhale and lower the bar slowly (2–3 seconds) to your mid-chest with elbows tucked at about 45 degrees.",
                        "Pause briefly without bouncing the bar off your chest.",
                        "Exhale and press the bar smoothly back up to the starting position."
                    ),
                    correctTechnique = "Keep your glutes and upper back on the bench, wrists straight, and elbows angled ~45° from your torso.",
                    commonMistakes = "Flaring elbows out to 90°, bouncing the bar off the chest, or lifting hips off the bench.",
                    diagramType = ExerciseDiagramType.BENCH_PRESS
                ),
                PrescribedExercise(
                    id = "mon_incline_db_press",
                    name = "Incline Dumbbell Press",
                    sets = 3,
                    repsDisplay = "12 reps",
                    defaultWeightLabel = "7.5–10 kg each",
                    defaultNumericWeightKg = 10.0,
                    restSeconds = 75,
                    musclesTargeted = "Upper Chest, Front Shoulders, Triceps",
                    startingPosition = "Set bench to a 30° incline. Sit back with feet flat and hold dumbbells at upper-chest height with palms facing forward.",
                    stepByStep = listOf(
                        "Brace your core and keep your shoulder blades pressed against the pad.",
                        "Press both dumbbells smoothly upward until arms are extended without slamming weights together.",
                        "Lower slowly until dumbbells reach upper-chest level with elbows slightly angled forward.",
                        "Repeat with steady control for all 12 reps."
                    ),
                    correctTechnique = "Use a 30° bench angle rather than 45°+ so the upper chest does the work instead of only the front shoulders.",
                    commonMistakes = "Setting the bench too steep, dropping weights too fast, or arching the lower back excessively.",
                    diagramType = ExerciseDiagramType.BENCH_PRESS
                ),
                PrescribedExercise(
                    id = "mon_seated_db_shoulder_press",
                    name = "Seated Dumbbell Shoulder Press",
                    sets = 3,
                    repsDisplay = "12 reps",
                    defaultWeightLabel = "7.5–10 kg each",
                    defaultNumericWeightKg = 7.5,
                    restSeconds = 75,
                    musclesTargeted = "Anterior & Lateral Deltoids (Shoulders), Triceps",
                    startingPosition = "Sit upright on a bench with back support, feet planted flat, holding dumbbells at ear level with elbows slightly in front of your torso.",
                    stepByStep = listOf(
                        "Brace your abs so your ribs stay down and lower back stays supported.",
                        "Press both dumbbells overhead in a smooth vertical path until arms are nearly straight.",
                        "Lower slowly back to ear/chin level under full control.",
                        "Keep your neck relaxed and eyes looking straight ahead."
                    ),
                    correctTechnique = "Keep elbows ~30° forward of your shoulders (scapular plane) to protect the shoulder joint.",
                    commonMistakes = "Arching the lower back away from the pad, shrugging shoulders toward ears, or using momentum.",
                    diagramType = ExerciseDiagramType.SHOULDER_PRESS
                ),
                PrescribedExercise(
                    id = "mon_tricep_dips",
                    name = "Tricep Dips",
                    sets = 3,
                    repsDisplay = "10 reps",
                    defaultWeightLabel = "Bodyweight",
                    defaultNumericWeightKg = 0.0,
                    restSeconds = 60,
                    musclesTargeted = "Triceps, Lower Chest, Front Shoulders",
                    startingPosition = "Grip parallel dip bars (or sturdy bench edge for beginner bench dips) with arms straight, shoulders depressed down away from ears, and torso upright.",
                    stepByStep = listOf(
                        "Keep elbows pointing backward close to your body.",
                        "Lower slowly until your upper arms are roughly parallel to the floor (about 90° elbow bend).",
                        "Press smoothly through your palms back to straight arms without locking harshly.",
                        "Stop early if you feel front-shoulder pinching; use assisted dips if needed."
                    ),
                    correctTechnique = "Keep your chest tall and shoulders pulled down and back throughout the movement.",
                    commonMistakes = "Dropping too deep below shoulder comfort, flaring elbows wide, or letting shoulders roll forward.",
                    diagramType = ExerciseDiagramType.DIPS_PUSHUP
                ),
                PrescribedExercise(
                    id = "mon_pushups",
                    name = "Push-ups",
                    sets = 3,
                    repsDisplay = "15 reps",
                    defaultWeightLabel = "Bodyweight",
                    defaultNumericWeightKg = 0.0,
                    restSeconds = 60,
                    musclesTargeted = "Chest, Triceps, Front Shoulders, Core",
                    startingPosition = "Place hands slightly wider than shoulders on the floor, fingers spread, legs extended straight behind you, body forming one straight line from head to heels.",
                    stepByStep = listOf(
                        "Squeeze your glutes and brace your core so hips do not sag.",
                        "Lower your chest toward the floor with elbows angled ~45° back.",
                        "Pause just above the floor without letting your stomach drop.",
                        "Push the floor away cleanly to return to the top."
                    ),
                    correctTechnique = "Maintain a rigid plank line from head to ankles on every rep. Drop to knees if form breaks.",
                    commonMistakes = "Letting hips sag, sticking hips up high, or doing half-range reps with flared elbows.",
                    diagramType = ExerciseDiagramType.DIPS_PUSHUP
                ),
                PrescribedExercise(
                    id = "mon_plank",
                    name = "Plank",
                    sets = 3,
                    repsDisplay = "45 sec",
                    defaultWeightLabel = "Bodyweight",
                    defaultNumericWeightKg = 0.0,
                    restSeconds = 45,
                    musclesTargeted = "Deep Core (Transverse Abdominis), Abs, Shoulders, Glutes",
                    startingPosition = "Rest on your forearms with elbows directly under shoulders, toes tucked under, and body in a straight horizontal line.",
                    stepByStep = listOf(
                        "Tuck your pelvis slightly and tighten your abs and glutes.",
                        "Keep your gaze at the floor between your hands so your neck stays neutral.",
                        "Breathe steadily through your nose and mouth for the full 45 seconds.",
                        "Stop and reset if your lower back starts to sag."
                    ),
                    correctTechnique = "Think about pulling your elbows slightly toward your toes to create strong core tension.",
                    commonMistakes = "Holding breath, letting the lower back dip, or raising hips into a tent.",
                    diagramType = ExerciseDiagramType.PLANK_CLIMBER,
                    isTimedOrCardio = true
                )
            )
        ),

        // TUESDAY — PULL (Back, Biceps)
        WeeklyWorkoutDay(
            dayOfWeek = 2,
            dayName = "Tuesday",
            splitTitle = "Pull",
            muscleFocus = "Back, Biceps",
            workoutFocus = WorkoutFocus.UPPER_PULL,
            estimatedMinutes = 50,
            safetyTip = "Initiate every pulling movement by drawing your shoulder blades down and back before bending your elbows.",
            exercises = listOf(
                PrescribedExercise(
                    id = "tue_pullups",
                    name = "Pull-ups",
                    sets = 4,
                    repsDisplay = "6–8 reps",
                    defaultWeightLabel = "Bodyweight (or assisted)",
                    defaultNumericWeightKg = 0.0,
                    restSeconds = 90,
                    musclesTargeted = "Lats (Latissimus Dorsi), Upper Back, Biceps, Forearms",
                    startingPosition = "Hang from a pull-up bar with an overhand grip slightly wider than shoulder width, arms fully extended, and core braced.",
                    stepByStep = listOf(
                        "Pull your shoulder blades down away from your ears to engage your back.",
                        "Drive your elbows down toward your ribs to pull your chest toward the bar.",
                        "Pause briefly once your chin clears the bar.",
                        "Lower slowly (2–3 seconds) all the way back to a controlled hang."
                    ),
                    correctTechnique = "Use resistance bands or an assisted machine if needed so every rep stays strict without swinging.",
                    commonMistakes = "Kipping/swinging legs, only doing half reps at the top, or shrugging shoulders forward.",
                    diagramType = ExerciseDiagramType.PULL_UP_LAT
                ),
                PrescribedExercise(
                    id = "tue_lat_pulldown",
                    name = "Lat Pulldown",
                    sets = 3,
                    repsDisplay = "12 reps",
                    defaultWeightLabel = "30–40 kg",
                    defaultNumericWeightKg = 35.0,
                    restSeconds = 75,
                    musclesTargeted = "Lats, Upper Back (Rhomboids), Biceps",
                    startingPosition = "Sit securely with thighs locked under the knee pad. Grip the wide bar slightly outside shoulder width and sit tall with a slight 10° lean back.",
                    stepByStep = listOf(
                        "Depress your shoulder blades first, then pull the bar smoothly down toward your upper chest.",
                        "Focus on pulling with your elbows rather than curling with your wrists.",
                        "Squeeze your lats gently for 1 second at collarbone level.",
                        "Return the bar smoothly overhead until arms are straight with controlled tension."
                    ),
                    correctTechnique = "Keep your torso steady; pull the bar to your upper chest — never behind your neck.",
                    commonMistakes = "Leaning far backward to heave weight down, pulling behind the neck, or letting the stack slam.",
                    diagramType = ExerciseDiagramType.PULL_UP_LAT
                ),
                PrescribedExercise(
                    id = "tue_seated_cable_row",
                    name = "Seated Cable Row",
                    sets = 3,
                    repsDisplay = "12 reps",
                    defaultWeightLabel = "25–35 kg",
                    defaultNumericWeightKg = 30.0,
                    restSeconds = 75,
                    musclesTargeted = "Mid-Back (Rhomboids, Mid-Traps), Lats, Rear Delts, Biceps",
                    startingPosition = "Sit upright with knees slightly bent, feet firmly on the footplate, neutral spine, holding the V-handle with arms extended.",
                    stepByStep = listOf(
                        "Keep your chest lifted and pull the handle straight toward your lower ribs/navel.",
                        "Draw your elbows back close to your sides and squeeze shoulder blades together.",
                        "Hold the peak contraction briefly for 1 second.",
                        "Extend arms forward slowly without rounding your lower back."
                    ),
                    correctTechnique = "Keep your torso stationary and upright; let the shoulder blades glide smoothly forward and back.",
                    commonMistakes = "Rocking torso violently back and forth, shrugging shoulders up, or rounding the lower spine.",
                    diagramType = ExerciseDiagramType.CABLE_ROW
                ),
                PrescribedExercise(
                    id = "tue_dumbbell_curl",
                    name = "Dumbbell Curl",
                    sets = 3,
                    repsDisplay = "12 reps",
                    defaultWeightLabel = "7.5–10 kg each",
                    defaultNumericWeightKg = 7.5,
                    restSeconds = 60,
                    musclesTargeted = "Biceps Brachii, Forearms",
                    startingPosition = "Stand tall with feet hip-width apart, dumbbells at your sides with palms facing forward and elbows tucked gently beside your ribs.",
                    stepByStep = listOf(
                        "Brace your core so your torso does not swing.",
                        "Curl the dumbbells smoothly upward toward your shoulders while keeping upper arms still.",
                        "Squeeze your biceps briefly at the top.",
                        "Lower slowly (2–3 seconds) back to near-straight arms."
                    ),
                    correctTechnique = "Keep elbows pinned softly at your sides and wrists neutral throughout every repetition.",
                    commonMistakes = "Swinging your lower back to lift heavy weights or letting elbows drift far forward.",
                    diagramType = ExerciseDiagramType.BICEP_CURL
                ),
                PrescribedExercise(
                    id = "tue_hammer_curl",
                    name = "Hammer Curl",
                    sets = 3,
                    repsDisplay = "10 reps",
                    defaultWeightLabel = "7.5–10 kg each",
                    defaultNumericWeightKg = 7.5,
                    restSeconds = 60,
                    musclesTargeted = "Brachialis, Forearms (Brachioradialis), Biceps",
                    startingPosition = "Stand tall holding dumbbells by your sides with a neutral grip (palms facing inward toward your thighs, thumbs pointing forward).",
                    stepByStep = listOf(
                        "Keep your elbows anchored close to your torso.",
                        "Curl both dumbbells straight up toward the front of your shoulders while maintaining the neutral grip.",
                        "Pause briefly at the top without shrugging.",
                        "Lower smoothly under control back to the starting position."
                    ),
                    correctTechnique = "Keep wrists locked straight in line with forearms to maximize forearm and brachialis engagement.",
                    commonMistakes = "Rotating palms open mid-rep, leaning back, or dropping the dumbbells too quickly.",
                    diagramType = ExerciseDiagramType.BICEP_CURL
                ),
                PrescribedExercise(
                    id = "tue_hanging_leg_raises",
                    name = "Hanging Leg Raises",
                    sets = 3,
                    repsDisplay = "12 reps",
                    defaultWeightLabel = "Bodyweight",
                    defaultNumericWeightKg = 0.0,
                    restSeconds = 60,
                    musclesTargeted = "Lower Abs, Hip Flexors, Grip & Forearms",
                    startingPosition = "Hang cleanly from a pull-up bar (or captain's chair) with shoulders slightly engaged, legs straight together, and zero body swing.",
                    stepByStep = listOf(
                        "Exhale and curl your pelvis slightly upward as you raise your legs toward hip height (or bend knees to chest for an easier variation).",
                        "Pause briefly at the top with strong ab contraction.",
                        "Lower legs slowly without letting your body swing backward.",
                        "Reset tension at the bottom before starting the next rep."
                    ),
                    correctTechnique = "Control the lowering phase and curl your pelvis upward slightly so abs work rather than just hip flexors.",
                    commonMistakes = "Swinging legs using momentum or arching the lower back sharply on the way down.",
                    diagramType = ExerciseDiagramType.CORE_FLOOR
                )
            )
        ),

        // WEDNESDAY — LEGS
        WeeklyWorkoutDay(
            dayOfWeek = 3,
            dayName = "Wednesday",
            splitTitle = "Legs",
            muscleFocus = "Quads, Hamstrings, Glutes, Calves",
            workoutFocus = WorkoutFocus.LOWER_BODY,
            estimatedMinutes = 55,
            safetyTip = "Warm up hips, knees, and ankles with 2 light bodyweight squat sets before loading the barbell or leg press.",
            exercises = listOf(
                PrescribedExercise(
                    id = "wed_barbell_squat",
                    name = "Barbell Squat",
                    sets = 4,
                    repsDisplay = "12 reps",
                    defaultWeightLabel = "20–30 kg",
                    defaultNumericWeightKg = 25.0,
                    restSeconds = 90,
                    musclesTargeted = "Quadriceps, Glutes, Hamstrings, Core",
                    startingPosition = "Rest the barbell across your upper traps (never on neck bones), stand with feet slightly wider than shoulder width and toes turned out ~15–20°.",
                    stepByStep = listOf(
                        "Take a deep breath into your belly and brace your core firmly.",
                        "Push your hips back and bend knees together, tracking knees in line with your toes.",
                        "Lower until thighs are roughly parallel to the floor (or as deep as your mobility allows with a flat back).",
                        "Drive evenly through your mid-foot and heels to stand tall."
                    ),
                    correctTechnique = "Keep heels planted on the floor, chest upright, and knees aligned over toes.",
                    commonMistakes = "Knees caving inward, heels lifting off the floor, or rounding the lower back at the bottom.",
                    diagramType = ExerciseDiagramType.SQUAT_LUNGE
                ),
                PrescribedExercise(
                    id = "wed_leg_press",
                    name = "Leg Press",
                    sets = 3,
                    repsDisplay = "12 reps",
                    defaultWeightLabel = "80–100 kg",
                    defaultNumericWeightKg = 90.0,
                    restSeconds = 90,
                    musclesTargeted = "Quadriceps, Glutes, Hamstrings",
                    startingPosition = "Sit firmly back in the leg press sled with lower back and glutes flat against the pad, feet hip-width apart in the middle of the footplate.",
                    stepByStep = listOf(
                        "Unlock the safety catches and brace your core.",
                        "Lower the sled slowly until knees reach ~90° bend without letting your lower back peel off the seat.",
                        "Press smoothly through your whole foot back up, stopping just short of locking knees straight.",
                        "Re-engage the safety latches completely when finished."
                    ),
                    correctTechnique = "Keep your tailbone glued to the backrest at all times and never lock your knees forcefully.",
                    commonMistakes = "Locking knees out straight under load, letting lower back curl off the pad, or placing knees too close together.",
                    diagramType = ExerciseDiagramType.SQUAT_LUNGE
                ),
                PrescribedExercise(
                    id = "wed_romanian_deadlift",
                    name = "Romanian Deadlift",
                    sets = 3,
                    repsDisplay = "10 reps",
                    defaultWeightLabel = "20–30 kg",
                    defaultNumericWeightKg = 25.0,
                    restSeconds = 90,
                    musclesTargeted = "Hamstrings, Glutes, Lower Back Stabilizers",
                    startingPosition = "Stand tall holding a barbell or dumbbells against your front thighs, feet hip-width apart, knees unlocked with a slight soft bend, shoulders pulled back.",
                    stepByStep = listOf(
                        "Brace your core and hinge at your hips by pushing your glutes straight backward.",
                        "Slide the bar closely down the front of your thighs and shins while keeping your back completely flat.",
                        "Stop when you feel a firm stretch in your hamstrings (typically just below knees).",
                        "Drive your hips forward and squeeze glutes to return to standing tall."
                    ),
                    correctTechnique = "Think of this as a horizontal hip hinge (hips back and forward), not squatting up and down.",
                    commonMistakes = "Rounding the lower back, letting the bar drift away from the legs, or hyperextending the back at the top.",
                    diagramType = ExerciseDiagramType.ROMANIAN_DEADLIFT
                ),
                PrescribedExercise(
                    id = "wed_walking_lunges",
                    name = "Walking Lunges",
                    sets = 3,
                    repsDisplay = "12 reps (per leg)",
                    defaultWeightLabel = "Bodyweight / light DB",
                    defaultNumericWeightKg = 0.0,
                    restSeconds = 60,
                    musclesTargeted = "Quads, Glutes, Hamstrings, Balance & Core",
                    startingPosition = "Stand tall with feet hip-width apart, hands on hips or holding light dumbbells at your sides.",
                    stepByStep = listOf(
                        "Take a controlled step forward and lower your back knee smoothly toward the floor.",
                        "Keep your front shin fairly vertical and torso upright.",
                        "Push strongly through your front heel to bring your back leg forward into the next step.",
                        "Alternate legs smoothly for 12 controlled reps per leg."
                    ),
                    correctTechnique = "Keep feet on parallel train tracks (hip-width) instead of a tightrope for steady balance.",
                    commonMistakes = "Front knee collapsing inward, slamming the back knee onto the floor, or leaning far forward.",
                    diagramType = ExerciseDiagramType.SQUAT_LUNGE
                ),
                PrescribedExercise(
                    id = "wed_standing_calf_raises",
                    name = "Standing Calf Raises",
                    sets = 4,
                    repsDisplay = "20 reps",
                    defaultWeightLabel = "Bodyweight / light load",
                    defaultNumericWeightKg = 0.0,
                    restSeconds = 45,
                    musclesTargeted = "Calves (Gastrocnemius & Soleus)",
                    startingPosition = "Stand with the balls of your feet on a raised step or flat floor, holding a rail lightly for balance, knees straight but not locked.",
                    stepByStep = listOf(
                        "Press up smoothly onto your toes as high as possible.",
                        "Hold the top squeeze for 1 full second.",
                        "Lower your heels slowly (2 seconds) until you feel a gentle stretch in the calves.",
                        "Avoid bouncing at the bottom."
                    ),
                    correctTechnique = "Use full range of motion and slow controlled tempo — calves respond best without bouncing.",
                    commonMistakes = "Bouncing rapidly up and down or rolling ankles outward toward the pinky toes.",
                    diagramType = ExerciseDiagramType.CALF_RAISE
                ),
                PrescribedExercise(
                    id = "wed_jump_squats",
                    name = "Jump Squats",
                    sets = 3,
                    repsDisplay = "10 reps",
                    defaultWeightLabel = "Bodyweight",
                    defaultNumericWeightKg = 0.0,
                    restSeconds = 60,
                    musclesTargeted = "Quads, Glutes, Calves, Athletic Power",
                    startingPosition = "Stand with feet shoulder-width apart on a cushioned surface, core braced and arms ready by your sides.",
                    stepByStep = listOf(
                        "Drop smoothly into a controlled quarter-to-half squat.",
                        "Explode upward through your legs, swinging arms gently to lift off the floor.",
                        "Land softly on the balls of your feet, immediately rolling to heels and bending knees to absorb impact.",
                        "Reset briefly before the next jump; substitute brisk bodyweight squats if knees feel sore."
                    ),
                    correctTechnique = "Prioritize quiet, soft landings with knees aligned over toes.",
                    commonMistakes = "Landing loudly with stiff locked knees or letting knees buckle inward on landing.",
                    diagramType = ExerciseDiagramType.BURPEE_JUMP
                )
            )
        ),

        // THURSDAY — ABS & CORE + CARDIO
        WeeklyWorkoutDay(
            dayOfWeek = 4,
            dayName = "Thursday",
            splitTitle = "Abs & Core + Cardio",
            muscleFocus = "Core, Obliques, Fat-Loss Cardio",
            workoutFocus = WorkoutFocus.CORE_MOBILITY,
            estimatedMinutes = 45,
            safetyTip = "Move slowly on every core exercise and exhale on the squeeze. Keep your neck relaxed—never yank on your head.",
            exercises = listOf(
                PrescribedExercise(
                    id = "thu_crunches",
                    name = "Crunches",
                    sets = 3,
                    repsDisplay = "20 reps",
                    defaultWeightLabel = "Bodyweight",
                    defaultNumericWeightKg = 0.0,
                    restSeconds = 45,
                    musclesTargeted = "Upper & Mid Abs (Rectus Abdominis)",
                    startingPosition = "Lie on your back on a mat with knees bent, feet flat on the floor, fingertips resting lightly beside your temples (not pulling your neck).",
                    stepByStep = listOf(
                        "Press your lower back gently into the mat.",
                        "Exhale and curl your shoulder blades just 2–3 inches off the mat by flexing your abs.",
                        "Pause for 1 second at peak contraction.",
                        "Lower slowly back down without fully losing core tension."
                    ),
                    correctTechnique = "Keep your chin slightly off your chest (as if holding an apple under your chin).",
                    commonMistakes = "Pulling the neck forward with your hands or sitting all the way up using hip flexors.",
                    diagramType = ExerciseDiagramType.CORE_FLOOR
                ),
                PrescribedExercise(
                    id = "thu_leg_raises",
                    name = "Leg Raises",
                    sets = 3,
                    repsDisplay = "15 reps",
                    defaultWeightLabel = "Bodyweight",
                    defaultNumericWeightKg = 0.0,
                    restSeconds = 45,
                    musclesTargeted = "Lower Abs, Deep Core Stabilizers",
                    startingPosition = "Lie flat on your back, legs extended together, hands placed lightly under the edges of your hips for lower-back support.",
                    stepByStep = listOf(
                        "Flatten your lower back firmly into the floor.",
                        "Raise both legs smoothly up to 90° while keeping abs tight.",
                        "Lower legs slowly (3 seconds) and stop just before your lower back lifts off the mat.",
                        "Bend knees slightly if you feel any lower-back strain."
                    ),
                    correctTechnique = "Only lower your feet as far as your lower back can stay glued to the mat.",
                    commonMistakes = "Letting the lower back arch off the floor or dropping legs quickly with gravity.",
                    diagramType = ExerciseDiagramType.CORE_FLOOR
                ),
                PrescribedExercise(
                    id = "thu_russian_twists",
                    name = "Russian Twists",
                    sets = 3,
                    repsDisplay = "20 reps (10/side)",
                    defaultWeightLabel = "Bodyweight",
                    defaultNumericWeightKg = 0.0,
                    restSeconds = 45,
                    musclesTargeted = "Obliques, Transverse Abdominis",
                    startingPosition = "Sit on the mat with knees bent, heels lightly resting on the floor, chest tall, and torso leaned back ~35–40°.",
                    stepByStep = listOf(
                        "Clasp your hands in front of your chest and brace your abs.",
                        "Rotate your ribcage smoothly to the right, keeping your spine long.",
                        "Return through center and rotate smoothly to the left.",
                        "Keep your hips steady so the rotation comes from your waist, not your arms."
                    ),
                    correctTechnique = "Keep heels on the floor until you can rotate smoothly without rounding your lower back.",
                    commonMistakes = "Slouching the spine or rapidly waving hands side-to-side without turning the torso.",
                    diagramType = ExerciseDiagramType.CORE_FLOOR
                ),
                PrescribedExercise(
                    id = "thu_bicycle_crunches",
                    name = "Bicycle Crunches",
                    sets = 3,
                    repsDisplay = "20 reps (10/side)",
                    defaultWeightLabel = "Bodyweight",
                    defaultNumericWeightKg = 0.0,
                    restSeconds = 45,
                    musclesTargeted = "Obliques, Upper & Lower Abs",
                    startingPosition = "Lie on your back with lower back pressed down, hands lightly behind ears, knees lifted to tabletop (90°).",
                    stepByStep = listOf(
                        "Exhale and rotate your right shoulder toward your left knee while extending your right leg straight out.",
                        "Pause briefly to feel your obliques engage.",
                        "Switch smoothly, bringing your left shoulder toward your right knee.",
                        "Keep the pace slow and controlled for all 20 reps."
                    ),
                    correctTechnique = "Think 'shoulder toward opposite knee' rather than twisting only your elbow.",
                    commonMistakes = "Pedaling too fast, pulling on the neck, or letting the lower back arch off the mat.",
                    diagramType = ExerciseDiagramType.CORE_FLOOR
                ),
                PrescribedExercise(
                    id = "thu_plank",
                    name = "Plank",
                    sets = 3,
                    repsDisplay = "60 sec",
                    defaultWeightLabel = "Bodyweight",
                    defaultNumericWeightKg = 0.0,
                    restSeconds = 45,
                    musclesTargeted = "Full Core, Glutes, Shoulders",
                    startingPosition = "Forearms on the mat with elbows directly under shoulders, legs extended straight, and body in a firm neutral line.",
                    stepByStep = listOf(
                        "Squeeze glutes, brace abs, and tuck your pelvis gently.",
                        "Keep breathing steadily throughout the full 60-second hold.",
                        "If lower back sags before 60 seconds, pause 5 seconds and finish the remaining time cleanly."
                    ),
                    correctTechnique = "Quality alignment beats holding a sagging plank; maintain straight line from ears to ankles.",
                    commonMistakes = "Sagging hips, holding breath, or looking straight ahead which strains the neck.",
                    diagramType = ExerciseDiagramType.PLANK_CLIMBER,
                    isTimedOrCardio = true
                ),
                PrescribedExercise(
                    id = "thu_mountain_climbers",
                    name = "Mountain Climbers",
                    sets = 3,
                    repsDisplay = "30 sec",
                    defaultWeightLabel = "Bodyweight",
                    defaultNumericWeightKg = 0.0,
                    restSeconds = 45,
                    musclesTargeted = "Core, Hip Flexors, Shoulders, Conditioning",
                    startingPosition = "Start in a high push-up plank with hands stacked directly under shoulders and body straight.",
                    stepByStep = listOf(
                        "Brace your abs and drive your right knee smoothly toward your chest.",
                        "Return your right foot back and immediately drive your left knee forward.",
                        "Maintain a crisp, steady rhythm for 30 seconds while keeping hips level."
                    ),
                    correctTechnique = "Keep your weight centered over your hands and avoid bouncing your hips up and down.",
                    commonMistakes = "Piking hips high in the air or letting hands drift far ahead of shoulders.",
                    diagramType = ExerciseDiagramType.PLANK_CLIMBER,
                    isTimedOrCardio = true
                ),
                PrescribedExercise(
                    id = "thu_treadmill",
                    name = "Treadmill",
                    sets = 1,
                    repsDisplay = "20–25 min",
                    defaultWeightLabel = "Brisk walk / light jog",
                    defaultNumericWeightKg = 0.0,
                    restSeconds = 60,
                    musclesTargeted = "Cardiovascular Endurance, Legs, Fat-Loss Conditioning",
                    startingPosition = "Step onto the treadmill belt, start at a gentle warm-up walk (3–4 km/h) for 3 minutes before setting your main pace.",
                    stepByStep = listOf(
                        "Choose a sustainable pace: brisk incline walk (5–6 km/h at 4–8% incline) or easy steady jog (7–8.5 km/h).",
                        "Maintain upright posture with relaxed shoulders and natural arm swing (avoid gripping rails tightly).",
                        "Hold steady conversational effort for 20–25 minutes.",
                        "Cool down with 2–3 minutes of slow walking at 0% incline."
                    ),
                    correctTechnique = "Aim for Zone 2–3 steady breathing (able to speak short sentences) to maximize fat oxidation and recovery.",
                    commonMistakes = "Holding onto handrails while leaning backward or starting too fast without warming up.",
                    diagramType = ExerciseDiagramType.CARDIO_RUN,
                    isTimedOrCardio = true
                )
            )
        ),

        // FRIDAY — FULL BODY CALISTHENICS
        WeeklyWorkoutDay(
            dayOfWeek = 5,
            dayName = "Friday",
            splitTitle = "Full Body Calisthenics",
            muscleFocus = "Full Body Strength & Conditioning",
            workoutFocus = WorkoutFocus.FULL_BODY_METABOLIC,
            estimatedMinutes = 45,
            safetyTip = "Prioritize clean full-range bodyweight reps over speed. Rest 60–90 seconds between sets to preserve form.",
            exercises = listOf(
                PrescribedExercise(
                    id = "fri_burpees",
                    name = "Burpees",
                    sets = 3,
                    repsDisplay = "10 reps",
                    defaultWeightLabel = "Bodyweight",
                    defaultNumericWeightKg = 0.0,
                    restSeconds = 75,
                    musclesTargeted = "Full Body, Quads, Chest, Core, Cardiovascular",
                    startingPosition = "Stand tall with feet shoulder-width apart and clear space behind you.",
                    stepByStep = listOf(
                        "Squat down and place both palms firmly on the floor in front of your feet.",
                        "Step or jump feet back cleanly into a rigid high plank (do not let hips sag).",
                        "Optional: perform one controlled push-up, then step or jump feet back to hands.",
                        "Stand tall and finish with a soft vertical hop (or step-up reach for low impact)."
                    ),
                    correctTechnique = "Keep your core braced when stepping or jumping into the plank to protect your lower back.",
                    commonMistakes = "Collapsing hips into the floor during the plank or landing heavily with locked knees.",
                    diagramType = ExerciseDiagramType.BURPEE_JUMP
                ),
                PrescribedExercise(
                    id = "fri_pushups",
                    name = "Push-ups",
                    sets = 3,
                    repsDisplay = "20 reps",
                    defaultWeightLabel = "Bodyweight",
                    defaultNumericWeightKg = 0.0,
                    restSeconds = 60,
                    musclesTargeted = "Chest, Triceps, Front Shoulders, Core",
                    startingPosition = "High plank with hands slightly wider than shoulders, core braced, glutes tight, straight head-to-heel line.",
                    stepByStep = listOf(
                        "Lower chest smoothly toward the floor with elbows at ~45°.",
                        "Push back up cleanly to full extension.",
                        "If form breaks before 20 reps, pause 5 seconds in plank or finish remaining reps with hands elevated on a bench."
                    ),
                    correctTechnique = "Full range of motion with tight core beats rushing partial reps.",
                    commonMistakes = "Sagging lower back, poking chin toward the floor, or flaring elbows straight out.",
                    diagramType = ExerciseDiagramType.DIPS_PUSHUP
                ),
                PrescribedExercise(
                    id = "fri_pullups",
                    name = "Pull-ups",
                    sets = 3,
                    repsDisplay = "Max controlled reps",
                    defaultWeightLabel = "Bodyweight",
                    defaultNumericWeightKg = 0.0,
                    restSeconds = 90,
                    musclesTargeted = "Lats, Upper Back, Biceps, Grip",
                    startingPosition = "Full hang on pull-up bar with overhand grip slightly wider than shoulders.",
                    stepByStep = listOf(
                        "Pull shoulder blades down and drive elbows toward ribs until chin clears the bar.",
                        "Lower slowly all the way back down with zero swinging.",
                        "Stop each set 1 rep before form breaks down."
                    ),
                    correctTechnique = "Every rep should look identical in tempo and control—no jerky kipping.",
                    commonMistakes = "Using leg momentum or cutting the bottom stretch short.",
                    diagramType = ExerciseDiagramType.PULL_UP_LAT
                ),
                PrescribedExercise(
                    id = "fri_goblet_squats",
                    name = "Goblet Squats",
                    sets = 3,
                    repsDisplay = "15 reps",
                    defaultWeightLabel = "10–15 kg DB/KB",
                    defaultNumericWeightKg = 12.0,
                    restSeconds = 60,
                    musclesTargeted = "Quads, Glutes, Core, Upper Back",
                    startingPosition = "Hold one dumbbell vertically against your chest by cupping the top head, elbows pointed down, feet slightly wider than shoulder width.",
                    stepByStep = listOf(
                        "Brace your core and keep your chest upright.",
                        "Sit hips back and down between your knees until elbows nearly brush inside your thighs.",
                        "Keep whole feet flat on the ground, then drive upward cleanly to standing."
                    ),
                    correctTechnique = "Keep the dumbbell hugged close to your sternum so your torso stays naturally upright.",
                    commonMistakes = "Letting elbows flare out, leaning chest down, or heels lifting off the floor.",
                    diagramType = ExerciseDiagramType.SQUAT_LUNGE
                ),
                PrescribedExercise(
                    id = "fri_mountain_climbers",
                    name = "Mountain Climbers",
                    sets = 3,
                    repsDisplay = "30 sec",
                    defaultWeightLabel = "Bodyweight",
                    defaultNumericWeightKg = 0.0,
                    restSeconds = 45,
                    musclesTargeted = "Core, Shoulders, Conditioning",
                    startingPosition = "High plank with wrists under shoulders, glutes and abs engaged.",
                    stepByStep = listOf(
                        "Alternate driving knees swiftly toward your chest while keeping hips level.",
                        "Breathe rhythmically for the full 30 seconds."
                    ),
                    correctTechnique = "Keep shoulders stacked directly over your hands throughout.",
                    commonMistakes = "Bouncing hips up and down or rounding the upper back.",
                    diagramType = ExerciseDiagramType.PLANK_CLIMBER,
                    isTimedOrCardio = true
                ),
                PrescribedExercise(
                    id = "fri_plank",
                    name = "Plank",
                    sets = 3,
                    repsDisplay = "1 min",
                    defaultWeightLabel = "Bodyweight",
                    defaultNumericWeightKg = 0.0,
                    restSeconds = 45,
                    musclesTargeted = "Core, Glutes, Shoulders",
                    startingPosition = "Forearm plank with elbows under shoulders and body in a straight neutral line.",
                    stepByStep = listOf(
                        "Engage abs, squeeze glutes, and maintain steady breathing for 1 minute.",
                        "Keep your gaze between your forearms for neutral neck alignment."
                    ),
                    correctTechnique = "Maintain constant abdominal bracing without allowing hips to drop.",
                    commonMistakes = "Sagging lower back or clasping hands tightly while shrugging shoulders.",
                    diagramType = ExerciseDiagramType.PLANK_CLIMBER,
                    isTimedOrCardio = true
                )
            )
        ),

        // SATURDAY — CARDIO
        WeeklyWorkoutDay(
            dayOfWeek = 6,
            dayName = "Saturday",
            splitTitle = "Cardio",
            muscleFocus = "Endurance, Conditioning & Mobility",
            workoutFocus = WorkoutFocus.FULL_BODY_METABOLIC,
            estimatedMinutes = 50,
            safetyTip = "Hydrate well before Saturday cardio, wear supportive running shoes, and always cool down with stretching.",
            exercises = listOf(
                PrescribedExercise(
                    id = "sat_running",
                    name = "Running",
                    sets = 1,
                    repsDisplay = "25–30 min",
                    defaultWeightLabel = "Steady pace",
                    defaultNumericWeightKg = 0.0,
                    restSeconds = 120,
                    musclesTargeted = "Cardiovascular System, Quads, Hamstrings, Calves, Core",
                    startingPosition = "Warm up with 3 minutes of brisk walking and light leg swings before beginning your steady run.",
                    stepByStep = listOf(
                        "Run tall with slight forward lean from the ankles, relaxed shoulders, and elbows bent ~90°.",
                        "Land lightly beneath your hips with a steady cadence.",
                        "Keep effort sustainable for 25–30 minutes (able to speak brief phrases).",
                        "Walk for 2 minutes at the end before starting HIIT."
                    ),
                    correctTechnique = "Short, light footstrikes reduce knee impact compared to heavy heel over-striding.",
                    commonMistakes = "Starting too fast in the first 5 minutes or tensing shoulders up toward ears.",
                    diagramType = ExerciseDiagramType.CARDIO_RUN,
                    isTimedOrCardio = true
                ),
                PrescribedExercise(
                    id = "sat_hiit",
                    name = "HIIT Sprint Intervals",
                    sets = 10,
                    repsDisplay = "30s sprint + 30s walk",
                    defaultWeightLabel = "10 rounds (10 min)",
                    defaultNumericWeightKg = 0.0,
                    restSeconds = 30,
                    musclesTargeted = "VO2 Max, Fat-Loss Conditioning, Lower Body Power",
                    startingPosition = "Stand ready on a flat safe track, park path, or treadmill (ensure warm-up is complete first).",
                    stepByStep = listOf(
                        "Sprint or run briskly at ~80–85% effort for 30 seconds with strong arm drive.",
                        "Slow down smoothly to a controlled recovery walk for 30 seconds.",
                        "Repeat for 10 total rounds (10 minutes total).",
                        "Finish with 2 minutes of easy walking to bring heart rate down gradually."
                    ),
                    correctTechnique = "Keep form crisp and controlled; pick a fast-run effort you can repeat across all 10 rounds.",
                    commonMistakes = "Going 100% all-out on round 1 and burning out, or stopping dead without walking between intervals.",
                    diagramType = ExerciseDiagramType.CARDIO_RUN,
                    isTimedOrCardio = true
                ),
                PrescribedExercise(
                    id = "sat_stretching",
                    name = "Stretching",
                    sets = 1,
                    repsDisplay = "15 min",
                    defaultWeightLabel = "Full-body cool-down",
                    defaultNumericWeightKg = 0.0,
                    restSeconds = 0,
                    musclesTargeted = "Hamstrings, Hip Flexors, Quads, Calves, Chest, Shoulders",
                    startingPosition = "Move to a mat or comfortable floor space after your heart rate has settled.",
                    stepByStep = listOf(
                        "Hold static stretches for 30–45 seconds per side: calves, hamstrings, quads, hip flexors, glutes, chest, and lats.",
                        "Breathe deeply and slowly—exhale to relax into a mild, comfortable tension.",
                        "Never bounce or force a joint into sharp pain."
                    ),
                    correctTechnique = "Stretch to gentle tension (around 5/10 intensity), never sharp pain.",
                    commonMistakes = "Bouncing during static stretches or rushing through in 2 minutes.",
                    diagramType = ExerciseDiagramType.STRETCH_RECOVERY,
                    isTimedOrCardio = true
                )
            )
        ),

        // SUNDAY — RECOVERY
        WeeklyWorkoutDay(
            dayOfWeek = 7,
            dayName = "Sunday",
            splitTitle = "Recovery",
            muscleFocus = "Rest, Light Walking & Mobility",
            workoutFocus = WorkoutFocus.CORE_MOBILITY,
            estimatedMinutes = 25,
            isRecoveryDay = true,
            safetyTip = "Muscle repair, fat loss, and hair/skin recovery happen during rest and quality sleep. Keep today gentle and restorative.",
            exercises = listOf(
                PrescribedExercise(
                    id = "sun_light_walking",
                    name = "Optional Light Walking",
                    sets = 1,
                    repsDisplay = "15–30 min easy pace",
                    defaultWeightLabel = "Optional recovery",
                    defaultNumericWeightKg = 0.0,
                    restSeconds = 0,
                    musclesTargeted = "Active Blood Flow, Joint Recovery, Stress Reduction",
                    startingPosition = "Wear comfortable walking shoes outdoors or indoors at a completely relaxed pace.",
                    stepByStep = listOf(
                        "Walk comfortably for 15–30 minutes at a relaxed conversational pace.",
                        "Focus on relaxed posture, gentle breathing, and sunlight exposure if outdoors.",
                        "Skip completely if your body feels fatigued and needs full rest."
                    ),
                    correctTechnique = "Keep intensity very low so recovery is enhanced rather than taxed.",
                    commonMistakes = "Turning recovery day into an intense run or extra heavy lifting session.",
                    diagramType = ExerciseDiagramType.STRETCH_RECOVERY,
                    isTimedOrCardio = true
                ),
                PrescribedExercise(
                    id = "sun_gentle_stretching",
                    name = "Gentle Stretching & Mobility",
                    sets = 1,
                    repsDisplay = "10–15 min",
                    defaultWeightLabel = "Restorative mobility",
                    defaultNumericWeightKg = 0.0,
                    restSeconds = 0,
                    musclesTargeted = "Thoracic Spine, Hips, Shoulders, Hamstrings, Lower Back",
                    startingPosition = "Sit or lie comfortably on a mat with slow nasal breathing.",
                    stepByStep = listOf(
                        "Perform gentle cat-cow spine mobility (8–10 slow cycles).",
                        "Hold child's pose, hip-flexor stretch, and seated hamstring stretch for 30–45 seconds each.",
                        "Finish with 2 minutes of slow belly breathing to lower stress."
                    ),
                    correctTechnique = "Stay relaxed, breathe deeply, and release muscle tightness from the week.",
                    commonMistakes = "Forcing painful deep stretches when muscles are cold.",
                    diagramType = ExerciseDiagramType.STRETCH_RECOVERY,
                    isTimedOrCardio = true
                )
            )
        )
    )

    fun dayFor(dayOfWeek: Int): WeeklyWorkoutDay =
        weeklySchedule.firstOrNull { it.dayOfWeek == dayOfWeek } ?: weeklySchedule.first()

    fun allExercises(): List<Pair<WeeklyWorkoutDay, PrescribedExercise>> =
        weeklySchedule.flatMap { day -> day.exercises.map { ex -> day to ex } }
}
