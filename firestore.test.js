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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

function pastDate(msOffset = 5000) {
  return new Date(Date.now() - msOffset);
}

function validMealPayload(uid = ALICE_UID) {
  const ts = pastDate(10000);
  return {
    userId: uid,
    weekKey: "2026-W50",
    dayOfWeek: 3,
    slot: "OBIAD",
    title: "Kotlet Schabowy",
    servings: 2,
    baseServings: 2,
    prepMinutes: 35,
    ingredients: [
      { name: "schab", amount: 400, unit: "g", missing: false },
      { name: "bułka tarta", amount: 60, unit: "g", missing: true },
      { name: "jajko", amount: 2, unit: "szt.", missing: false },
    ],
    recipe: "Steki schabowe rozbić tłuczkiem, oprószyć solą i pieprzem.",
    notes: "Najlepszy z młodymi ziemniakami",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validRecipePayload(uid = ALICE_UID) {
  const ts = pastDate(10000);
  return {
    userId: uid,
    title: "Kotlet Schabowy",
    defaultSlot: "OBIAD",
    baseServings: 2,
    prepMinutes: 35,
    ingredients: [
      { name: "schab", amount: 400, unit: "g", missing: false },
      { name: "mąka", amount: 40, unit: "g", missing: false },
    ],
    recipe: "Steki schabowe rozbić i panierować.",
    favorite: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validShoppingPayload(uid = ALICE_UID) {
  const ts = pastDate(10000);
  return {
    userId: uid,
    name: "bułka tarta",
    amount: 60,
    unit: "g",
    category: "PIECZYWO",
    checked: false,
    sourceMealTitle: "Kotlet Schabowy",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user cannot read or write any user collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("meals").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("meals")
      .doc("meal_1")
      .set(validMealPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("shopping_items").get()
  );
});

test("User profile create and update respect schema and immutability", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(10000);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      seededStarter: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject ghost field on profile
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(1000),
    })
  );

  // Reject another user reading or modifying Alice's profile
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).set({
      userId: BOB_UID,
      seededStarter: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Meals: owner create, partial update (move/servings/ingredients), list query, and security bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const mealsCol = aliceDb.collection("users").doc(ALICE_UID).collection("meals");

  // Create valid meal (without @DocumentId `id` field)
  await assertSucceeds(mealsCol.doc("meal_1").set(validMealPayload(ALICE_UID)));

  // List query matching Kotlin MealRepository
  await assertSucceeds(mealsCol.where("weekKey", "==", "2026-W50").get());

  // Partial update: scale servings
  await assertSucceeds(
    mealsCol.doc("meal_1").update({
      servings: 4,
      updatedAt: pastDate(1000),
    })
  );

  // Partial update: move meal to another day and slot
  await assertSucceeds(
    mealsCol.doc("meal_1").update({
      weekKey: "2026-W51",
      dayOfWeek: 7,
      slot: "KOLACJA",
      updatedAt: pastDate(500),
    })
  );

  // Reject @DocumentId `id` field in payload
  const withId = { ...validMealPayload(ALICE_UID), id: "meal_2" };
  await assertFails(mealsCol.doc("meal_2").set(withId));

  // Reject invalid slot enum
  const badSlot = { ...validMealPayload(ALICE_UID), slot: "DESER" };
  await assertFails(mealsCol.doc("meal_3").set(badSlot));

  // Reject out-of-range servings or dayOfWeek
  const badServings = { ...validMealPayload(ALICE_UID), servings: 99 };
  await assertFails(mealsCol.doc("meal_4").set(badServings));

  // Reject future timestamp
  const futurePayload = {
    ...validMealPayload(ALICE_UID),
    createdAt: new Date(Date.now() + 60000),
    updatedAt: new Date(Date.now() + 60000),
  };
  await assertFails(mealsCol.doc("meal_5").set(futurePayload));

  // Reject immutable createdAt modification on update
  await assertFails(
    mealsCol.doc("meal_1").update({
      createdAt: pastDate(200),
      updatedAt: pastDate(200),
    })
  );

  // Cross-user isolation
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("meals").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("meals").doc("meal_1").delete()
  );
});

test("Recipes and Shopping Items: owner CRUD succeeds, invalid/cross-user writes fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const recipesCol = aliceDb.collection("users").doc(ALICE_UID).collection("recipes");
  const shoppingCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("shopping_items");

  await assertSucceeds(recipesCol.doc("rec_1").set(validRecipePayload(ALICE_UID)));
  await assertSucceeds(recipesCol.get());
  await assertSucceeds(
    recipesCol.doc("rec_1").update({
      favorite: false,
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(shoppingCol.doc("shop_1").set(validShoppingPayload(ALICE_UID)));
  await assertSucceeds(shoppingCol.get());
  await assertSucceeds(
    shoppingCol.doc("shop_1").update({
      checked: true,
      updatedAt: pastDate(1000),
    })
  );

  // Reject negative shopping amount or ghost field
  await assertFails(
    shoppingCol.doc("shop_2").set({
      ...validShoppingPayload(ALICE_UID),
      amount: -5,
    })
  );
  await assertFails(
    shoppingCol.doc("shop_1").update({
      ghostField: "hack",
      updatedAt: pastDate(500),
    })
  );

  // Cross-user isolation
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("recipes").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("shopping_items").get()
  );
});
