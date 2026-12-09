const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validCoreProfile(uid, now, overrides = {}) {
  return {
    userId: uid,
    displayName: "Sung Jinwoo",
    age: 26,
    biologicalSex: "MALE",
    heightCm: 178.0,
    weightKg: 74.0,
    country: "India",
    unitSystem: "METRIC",
    activityLevel: "MODERATE",
    primaryGoal: "LEAN_RECOMP",
    healthGoals: ["HAIR_HEALTH", "LEAN_MUSCLE"],
    onboardingStep: 7,
    reducedMotion: false,
    calibrated: true,
    totalXp: 150,
    targetCalories: 2450,
    targetProteinG: 148,
    targetCarbsG: 280,
    targetFatG: 75,
    targetFiberG: 34,
    targetWaterMl: 2800,
    targetIronMg: 8.0,
    targetZincMg: 11.0,
    targetVitaminDIu: 600,
    targetBiotinMcg: 30,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validLifestyleProfile(uid, now, overrides = {}) {
  return {
    userId: uid,
    dietType: "NON_VEGETARIAN",
    allergies: ["Peanuts"],
    intolerances: ["Lactose"],
    dislikedIngredients: ["Bitter gourd"],
    regionalCuisine: "Indian",
    dailyFoodBudget: "₹400/day",
    fitnessLevel: "INTERMEDIATE",
    workoutSetting: "GYM",
    availableEquipment: ["Dumbbells", "Barbell & Rack"],
    weeklyWorkoutDays: 4,
    physicalLimitations: "Mild left knee soreness on deep squats",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validClinicalProfile(uid, now, overrides = {}) {
  return {
    userId: uid,
    hairConcerns: ["Hair thinning", "Crown thinning"],
    hairPhotoRefs: ["/data/user/0/app/files/hair_photos/crown_1.jpg"],
    dermatologistDiagnosis: "Early pattern thinning noted in 2025",
    labResultsSummary: "Ferritin 45 ng/mL, Vitamin D 21 ng/mL",
    confirmedDeficiencies: ["VITAMIN D"],
    existingSupplements: ["Omega-3"],
    prescribedMedications: ["Topical Minoxidil 5% (clinician prescribed)"],
    dietaryRestrictions: ["No Beef"],
    medicalContext: "Routine annual labs reviewed with physician.",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write core, lifestyle, or clinical profiles", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validCoreProfile(ALICE_UID, now)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("health_profile").doc("lifestyle").set(validLifestyleProfile(ALICE_UID, now)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("health_profile").doc("clinical").set(validClinicalProfile(ALICE_UID, now)));
});

test("Owner can save partial onboarding draft across core/lifestyle/clinical, complete, and edit anytime", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Partial draft at Step 3 (calibrated=false, onboardingStep=3)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(
      validCoreProfile(ALICE_UID, created, { calibrated: false, onboardingStep: 3, totalXp: 0 })
    )
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("health_profile").doc("lifestyle").set(validLifestyleProfile(ALICE_UID, created))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("health_profile").doc("clinical").set(validClinicalProfile(ALICE_UID, created))
  );

  // Resume and complete Step 7 (+100 XP)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      onboardingStep: 7,
      calibrated: true,
      totalXp: 100,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Edit anytime on lifestyle & clinical
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("health_profile").doc("lifestyle").update({
      weeklyWorkoutDays: 5,
      workoutSetting: "HYBRID",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("health_profile").doc("clinical").update({
      hairConcerns: ["Diffuse shedding", "Dandruff"],
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Validation rejects invalid weeklyWorkoutDays, invalid fitnessLevel, extreme calories, XP cheat, and ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validCoreProfile(ALICE_UID, created)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("health_profile").doc("lifestyle").set(validLifestyleProfile(ALICE_UID, created)));

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("health_profile").doc("lifestyle").update({
      weeklyWorkoutDays: 9,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("health_profile").doc("lifestyle").update({
      fitnessLevel: "GODLIKE",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalXp: 5200,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      targetCalories: 800,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice health_profile documents", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(ALICE_UID).set(validCoreProfile(ALICE_UID, created));
    await db.collection("users").doc(ALICE_UID).collection("health_profile").doc("lifestyle").set(validLifestyleProfile(ALICE_UID, created));
    await db.collection("users").doc(ALICE_UID).collection("health_profile").doc("clinical").set(validClinicalProfile(ALICE_UID, created));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("health_profile").doc("lifestyle").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("health_profile").doc("clinical").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("health_profile").doc("clinical").update({
      dermatologistDiagnosis: "Hacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Legacy Phase 1 user document migrates cleanly to Phase 2 and permits XP updates", async () => {
  const created = new Date(Date.now() - 20000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Legacy Player",
      age: 26,
      biologicalSex: "MALE",
      heightCm: 175.0,
      weightKg: 72.0,
      activityLevel: "MODERATE",
      primaryGoal: "LEAN_RECOMP",
      dietType: "OMNIVORE",
      allergies: ["Peanuts"],
      confirmedDeficiencies: [],
      medicalContext: "",
      reducedMotion: false,
      calibrated: true,
      totalXp: 100,
      targetCalories: 2300,
      targetProteinG: 140,
      targetCarbsG: 260,
      targetFatG: 70,
      targetFiberG: 32,
      targetWaterMl: 2700,
      targetIronMg: 8.0,
      targetZincMg: 11.0,
      targetVitaminDIu: 600,
      targetBiotinMcg: 30,
      createdAt: created,
      updatedAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      country: "India",
      unitSystem: "METRIC",
      healthGoals: ["GENERAL_HEALTH"],
      onboardingStep: 7,
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalXp: 150,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Phase 3: Owner can create, edit, and delete food_logs, custom_recipes, and meal_plans while invalid data and cross-user access fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 3000);

  // 1. Food log entry create, portion edit, delete
  const logRef = aliceDb.collection("users").doc(ALICE_UID).collection("food_logs").doc("log_1");
  await assertSucceeds(
    logRef.set({
      userId: ALICE_UID,
      dateKey: "2026-12-08",
      mealSlot: "BREAKFAST",
      foodId: "icmr_moong_dal_cooked",
      foodName: "Cooked Yellow Moong Dal (Tadka)",
      sourceType: "ICMR_NIN",
      category: "INDIAN_MEAL",
      portionGrams: 150.0,
      measureLabel: "1 katori / bowl (150 g)",
      measureQuantity: 1.0,
      calories: 174,
      proteinG: 10.8,
      carbsG: 26.7,
      fatG: 2.7,
      fiberG: 6.15,
      nutrientsPer100g: { calories_kcal: 116.0, protein_g: 7.2, iron_mg: 1.6 },
      scaledNutrients: { calories_kcal: 174.0, protein_g: 10.8, iron_mg: 2.4 },
      createdAt: now,
      updatedAt: now,
    })
  );

  // Edit portionGrams
  await assertSucceeds(
    logRef.update({
      portionGrams: 225.0,
      measureQuantity: 1.5,
      calories: 261,
      scaledNutrients: { calories_kcal: 261.0, protein_g: 16.2, iron_mg: 3.6 },
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid portionGrams <= 0 or invalid mealSlot
  await assertFails(
    logRef.update({
      portionGrams: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    logRef.update({
      mealSlot: "MIDNIGHT_FEAST",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user Bob cannot read or delete Alice's food log
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("food_logs").doc("log_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("food_logs").doc("log_1").delete()
  );

  // Owner can delete food log
  await assertSucceeds(logRef.delete());

  // 2. Custom recipe create & delete
  const recipeRef = aliceDb.collection("users").doc(ALICE_UID).collection("custom_recipes").doc("rec_1");
  await assertSucceeds(
    recipeRef.set({
      userId: ALICE_UID,
      name: "High-Protein Paneer Spinach Bowl",
      category: "HOMEMADE_RECIPE",
      isRecipe: true,
      isVegetarian: true,
      servingLabel: "1 bowl",
      servingGrams: 250.0,
      totalBatchGrams: 500.0,
      ingredientSummary: ["Paneer (200 g)", "Spinach (300 g)"],
      nutrientsPer100g: { calories_kcal: 120.0, protein_g: 9.3, iron_mg: 2.3 },
      createdAt: now,
      updatedAt: now,
    })
  );

  // 3. Meal plan doc create (enforces >= 1200 kcal floor)
  const planRef = aliceDb.collection("users").doc(ALICE_UID).collection("meal_plans").doc("active");
  await assertSucceeds(
    planRef.set({
      userId: ALICE_UID,
      planMode: "DAILY",
      focusPreset: "HAIR_HEALTH",
      safeDailyCalorieTarget: 2050,
      aiCoachSummary: "Balanced folate, iron, and protein plan using ICMR-NIN & USDA foods.",
      safetyNotice: "All nutrient totals are deterministically calculated from database compositions.",
      planJson: "{\"days\":[]}",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject extreme calorie restriction (< 1200 kcal)
  await assertFails(
    planRef.update({
      safeDailyCalorieTarget: 900,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Phase 5: Owner can create, update, and delete hair_journal and hair_treatments while invalid scores and cross-user access fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 3000);

  // 1. Hair journal entry create & update
  const journalRef = aliceDb.collection("users").doc(ALICE_UID).collection("hair_journal").doc("hj_1");
  await assertSucceeds(
    journalRef.set({
      userId: ALICE_UID,
      dateKey: "2026-12-08",
      frontalPhotoRef: "/data/user/0/app/files/hair_photos/frontal_1.jpg",
      crownPhotoRef: "/data/user/0/app/files/hair_photos/crown_1.jpg",
      topPhotoRef: "",
      hairlineVisualScore: 3,
      crownVisualScore: 3,
      densityAppearanceScore: 3,
      sheddingLevel: "NORMAL_LOW",
      estimatedShedCount: 45,
      dandruffLevel: "MILD",
      itchingLevel: "NONE",
      scalpNotes: "Mild dry flakes near temples",
      generalNotes: "Baseline frontal and crown photos uploaded",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Update visual scores and notes
  await assertSucceeds(
    journalRef.update({
      topPhotoRef: "/data/user/0/app/files/hair_photos/top_1.jpg",
      hairlineVisualScore: 4,
      estimatedShedCount: 40,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject out-of-range visual score (> 5) or invalid sheddingLevel
  await assertFails(
    journalRef.update({
      hairlineVisualScore: 9,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    journalRef.update({
      sheddingLevel: "UNKNOWN_LEVEL",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user Bob cannot read or delete Alice's hair journal
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("hair_journal").doc("hj_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("hair_journal").doc("hj_1").delete()
  );

  // 2. Hair treatment record create, adherence toggle, and side effect update
  const treatRef = aliceDb.collection("users").doc(ALICE_UID).collection("hair_treatments").doc("ht_1");
  await assertSucceeds(
    treatRef.set({
      userId: ALICE_UID,
      productName: "Minichek-F 5% minoxidil",
      activeIngredients: "Minoxidil 5% w/v + Finasteride 0.1% w/v topical solution",
      ingredientsVerified: true,
      prescribedFrequency: "Topical application once daily as prescribed",
      weeklyTargetDoses: 7,
      startDate: "2026-12-01",
      reminderTime: "21:30",
      reminderEnabled: true,
      completedDates: ["2026-12-07"],
      reportedSideEffects: [],
      sideEffectNotes: "",
      nextFollowUpDate: "2027-01-15",
      prescribingClinician: "Dr. Rao (Dermatology)",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Log today's dose completion and a side effect
  await assertSucceeds(
    treatRef.update({
      completedDates: ["2026-12-07", "2026-12-08"],
      reportedSideEffects: ["Scalp redness or irritation"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid weeklyTargetDoses (0 or > 21)
  await assertFails(
    treatRef.update({
      weeklyTargetDoses: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user Bob cannot access Alice's treatment tracker
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("hair_treatments").doc("ht_1").get()
  );

  // Owner can delete journal entry and treatment
  await assertSucceeds(journalRef.delete());
  await assertSucceeds(treatRef.delete());
});

test("Phase 6-8: Owner can create/update/delete workout_logs, body_metrics, and assistant_messages while invalid ranges and cross-user access fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 3000);

  // 1. Workout session log create, update, delete
  const workoutRef = aliceDb.collection("users").doc(ALICE_UID).collection("workout_logs").doc("wk_1");
  await assertSucceeds(
    workoutRef.set({
      userId: ALICE_UID,
      dateKey: "2026-12-08",
      focusType: "UPPER_PUSH",
      workoutTitle: "Day 1: Upper Body Push Hypertrophy",
      durationMinutes: 45,
      totalSetsCompleted: 12,
      totalVolumeKg: 1450.0,
      rpeScore: 7,
      estimatedCaloriesBurned: 310,
      exercisesCompleted: ["Incline Dumbbell Bench Press 4x10", "Neutral-Grip Scapular Lateral Raise 4x12"],
      sessionNotes: "Felt strong on chest press; kept shoulder-friendly grip.",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    workoutRef.update({
      durationMinutes: 50,
      estimatedCaloriesBurned: 345,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid durationMinutes (< 5) or invalid focusType
  await assertFails(
    workoutRef.update({
      durationMinutes: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    workoutRef.update({
      focusType: "INVALID_FOCUS",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user Bob cannot read or delete Alice's workout log
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("workout_logs").doc("wk_1").get()
  );

  // 2. Body metric check-in create & validation
  const metricRef = aliceDb.collection("users").doc(ALICE_UID).collection("body_metrics").doc("bm_1");
  await assertSucceeds(
    metricRef.set({
      userId: ALICE_UID,
      dateKey: "2026-12-08",
      weightKg: 73.4,
      waistCm: 81.5,
      bodyFatPercent: 16.2,
      leanMassKg: 61.5,
      notes: "Morning fasted check-in",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject impossible weightKg (< 30)
  await assertFails(
    metricRef.update({
      weightKg: 12.0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // 3. AI Personal Health Assistant message create & immutability
  const msgRef = aliceDb.collection("users").doc(ALICE_UID).collection("assistant_messages").doc("msg_1");
  await assertSucceeds(
    msgRef.set({
      userId: ALICE_UID,
      role: "ASSISTANT",
      content: "Based on your logged meals today, you have reached 78% of your iron target and completed 1 upper-body workout.",
      safetyTags: ["GROUNDED_IN_FIRESTORE", "NO_PRESCRIPTION_OR_DIAGNOSIS"],
      createdAt: now,
    })
  );

  // Assistant messages are immutable on update, but owner can delete chat history
  await assertFails(
    msgRef.update({
      content: "Modified message",
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("assistant_messages").doc("msg_1").get()
  );

  // 4. XP event for WORKOUT_COMPLETE
  const xpRef = aliceDb.collection("users").doc(ALICE_UID).collection("xp_events").doc("xp_wk_1");
  await assertSucceeds(
    xpRef.set({
      userId: ALICE_UID,
      source: "WORKOUT_COMPLETE",
      title: "Completed Workout: Day 1 Upper Push",
      xpDelta: 45,
      dateKey: "2026-12-08",
      createdAt: now,
    })
  );

  await assertSucceeds(workoutRef.delete());
  await assertSucceeds(metricRef.delete());
  await assertSucceeds(msgRef.delete());
});

test("Phase 7 RPG Engine: quest_history enforces deterministic anti-duplication IDs, health guardrails, legitimate missed states, and immutability", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // 1. Valid COMPLETED daily quest with deterministic ID {periodKey}_{questCode}
  const breakfastRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("quest_history")
    .doc("2026-12-08_COMPLETE_BREAKFAST");

  await assertSucceeds(
    breakfastRef.set({
      userId: ALICE_UID,
      periodKey: "2026-12-08",
      questCode: "COMPLETE_BREAKFAST",
      questTitle: "Complete breakfast",
      periodType: "DAILY",
      status: "COMPLETED",
      xpAwarded: 25,
      attributeTarget: "NUTRITION",
      verifiedActivitySummary: "Verified Breakfast: Oats & Eggs (420 kcal)",
      healthyGuardrailPassed: true,
      completedAtEpochMs: Date.now() - 2000,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 2. Prevent duplicate XP: attempting to overwrite/update or delete an already completed quest MUST FAIL
  await assertFails(
    breakfastRef.update({
      xpAwarded: 50,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(breakfastRef.delete());

  // 3. Attempting to use a non-deterministic ID to bypass anti-duplication MUST FAIL
  const fakeDupRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("quest_history")
    .doc("random_dup_id_123");
  await assertFails(
    fakeDupRef.set({
      userId: ALICE_UID,
      periodKey: "2026-12-08",
      questCode: "COMPLETE_BREAKFAST",
      questTitle: "Complete breakfast",
      periodType: "DAILY",
      status: "COMPLETED",
      xpAwarded: 25,
      attributeTarget: "NUTRITION",
      verifiedActivitySummary: "Duplicate attempt",
      healthyGuardrailPassed: true,
      completedAtEpochMs: Date.now() - 1000,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 4. Attempting to claim XP when healthyGuardrailPassed is false (e.g. severe restriction or overtraining) MUST FAIL
  const unsafeQuestRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("quest_history")
    .doc("2026-12-08_MEET_PROTEIN_TARGET");
  await assertFails(
    unsafeQuestRef.set({
      userId: ALICE_UID,
      periodKey: "2026-12-08",
      questCode: "MEET_PROTEIN_TARGET",
      questTitle: "Meet protein target",
      periodType: "DAILY",
      status: "COMPLETED",
      xpAwarded: 35,
      attributeTarget: "NUTRITION",
      verifiedActivitySummary: "Unsafe 800 kcal restriction day",
      healthyGuardrailPassed: false,
      completedAtEpochMs: Date.now() - 1000,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 5. Legitimate MISSED task state succeeds ONLY with xpAwarded == 0
  const missedWorkoutRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("quest_history")
    .doc("2026-12-08_COMPLETE_WORKOUT");
  await assertFails(
    missedWorkoutRef.set({
      userId: ALICE_UID,
      periodKey: "2026-12-08",
      questCode: "COMPLETE_WORKOUT",
      questTitle: "Complete workout",
      periodType: "DAILY",
      status: "MISSED",
      xpAwarded: 45, // Cannot award XP on a MISSED quest!
      attributeTarget: "STRENGTH",
      verifiedActivitySummary: "Rest / recovery day",
      healthyGuardrailPassed: true,
      completedAtEpochMs: Date.now() - 1000,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    missedWorkoutRef.set({
      userId: ALICE_UID,
      periodKey: "2026-12-08",
      questCode: "COMPLETE_WORKOUT",
      questTitle: "Complete workout",
      periodType: "DAILY",
      status: "MISSED",
      xpAwarded: 0,
      attributeTarget: "STRENGTH",
      verifiedActivitySummary: "Scheduled rest and recovery day",
      healthyGuardrailPassed: true,
      completedAtEpochMs: Date.now() - 1000,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 6. Cross-user isolation blocks Bob from reading Alice's quest history
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("quest_history")
      .doc("2026-12-08_COMPLETE_BREAKFAST")
      .get()
  );
});

test("Phase 9: Owner can create, update, and delete grocery_items and update notification preferences while invalid quantities and cross-user access fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 3000);

  // 1. Smart Grocery item create, quantity edit, purchased toggle, delete
  const groceryRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("grocery_items")
    .doc("groc_icmr_paneer_bhurji");

  await assertSucceeds(
    groceryRef.set({
      userId: ALICE_UID,
      foodId: "icmr_paneer_bhurji",
      foodName: "Paneer (Cottage Cheese)",
      category: "PROTEIN_DAIRY_EGGS_MEAT",
      dailyQuantityGrams: 150.0,
      weeklyQuantityGrams: 1050.0,
      quantityDisplayLabel: "150 g/day • 1.05 kg/week",
      estimatedWeeklyCost: 441.0,
      costSupported: true,
      currencySymbol: "₹",
      purchased: false,
      sourcePlanLabel: "7-Day Meal Plan (High-Protein Protocol)",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    groceryRef.update({
      dailyQuantityGrams: 200.0,
      weeklyQuantityGrams: 1400.0,
      purchased: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject negative/zero quantity or invalid category
  await assertFails(
    groceryRef.update({
      dailyQuantityGrams: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user Bob cannot read or delete Alice's grocery item
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("grocery_items")
      .doc("groc_icmr_paneer_bhurji")
      .get()
  );

  await assertSucceeds(groceryRef.delete());

  // 2. Notification preferences create & update (including master disable toggle)
  const notifRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("health_profile")
    .doc("notifications");

  await assertSucceeds(
    notifRef.set({
      userId: ALICE_UID,
      masterRemindersEnabled: true,
      mealRemindersEnabled: true,
      mealReminderTime: "08:30",
      hydrationRemindersEnabled: true,
      hydrationIntervalHours: 2,
      workoutRemindersEnabled: true,
      workoutReminderTime: "18:00",
      treatmentRemindersEnabled: true,
      treatmentReminderTime: "21:00",
      weeklyReportRemindersEnabled: true,
      weeklyReportDay: "SUNDAY",
      questRemindersEnabled: true,
      questReminderTime: "20:00",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    notifRef.update({
      masterRemindersEnabled: false,
      treatmentRemindersEnabled: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("health_profile")
      .doc("notifications")
      .get()
  );
});






