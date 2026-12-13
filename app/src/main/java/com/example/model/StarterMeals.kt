package com.example.model

object StarterMeals {

    fun starterMealsForWeek(userId: String, weekKey: String): List<PlannedMeal> = listOf(
        // Poniedziałek
        PlannedMeal(
            userId = userId,
            weekKey = weekKey,
            dayOfWeek = 1,
            slot = MealSlot.SNIADANIE.name,
            title = "Jajecznica ze szczypiorkiem i chlebem",
            servings = 2,
            baseServings = 2,
            prepMinutes = 12,
            ingredients = listOf(
                IngredientItem("jajko", 4.0, "szt.", false),
                IngredientItem("masło", 20.0, "g", false),
                IngredientItem("szczypiorek", 1.0, "pęczek", true),
                IngredientItem("chleb żytni", 4.0, "kromki", false),
                IngredientItem("pomidor", 2.0, "szt.", true),
            ),
            recipe = "1. Szczypiorek drobno posiekać, a pomidory pokroić w ćwiartki.\n" +
                "2. Na patelni rozpuścić masło na małym ogniu.\n" +
                "3. Wbić jajka, delikatnie mieszać drewnianą łopatką do uzyskania kremowej konsystencji.\n" +
                "4. Doprawić solą i świeżo mielonym pieprzem, posypać szczypiorkiem i podawać z chlebem żytnim."
        ),
        PlannedMeal(
            userId = userId,
            weekKey = weekKey,
            dayOfWeek = 1,
            slot = MealSlot.OBIAD.name,
            title = "Kotlet Schabowy",
            servings = 2,
            baseServings = 2,
            prepMinutes = 35,
            ingredients = listOf(
                IngredientItem("schab", 400.0, "g", false),
                IngredientItem("bułka tarta", 80.0, "g", true),
                IngredientItem("mąka", 40.0, "g", false),
                IngredientItem("jajko", 2.0, "szt.", false),
                IngredientItem("ziemniaki", 500.0, "g", true),
                IngredientItem("surówka", 250.0, "g", true),
            ),
            recipe = "1. Steki schabowe rozbić tłuczkiem przez folię spożywczą na cienkie plastry i oprószyć solą oraz pieprzem.\n" +
                "2. Każdy kotlet obtoczyć kolejno w mące, roztrzepanym jajku i bułce tartej.\n" +
                "3. Smażyć na dobrze rozgrzanym tłuszczu na złoty kolor po około 3–4 minuty z każdej strony.\n" +
                "4. Ziemniaki obrać, ugotować w osolonej wodzie i posypać koperkiem. Podawać gorące z ulubioną surówką."
        ),
        PlannedMeal(
            userId = userId,
            weekKey = weekKey,
            dayOfWeek = 1,
            slot = MealSlot.KOLACJA.name,
            title = "Pasta twarogowa z rzodkiewką",
            servings = 2,
            baseServings = 2,
            prepMinutes = 10,
            ingredients = listOf(
                IngredientItem("twaróg półtłusty", 200.0, "g", true),
                IngredientItem("jogurt naturalny", 3.0, "łyżki", false),
                IngredientItem("rzodkiewka", 1.0, "pęczek", true),
                IngredientItem("bułka grahamka", 2.0, "szt.", false),
            ),
            recipe = "1. Twaróg rozgnieść widelcem i wymieszać z jogurtem naturalnym na gładką masę.\n" +
                "2. Rzodkiewkę pokroić w drobną kostkę lub zetrzeć na tarce i dodać do twarogu.\n" +
                "3. Doprawić solą i pieprzem, podawać na świeżym pieczywie."
        ),

        // Wtorek
        PlannedMeal(
            userId = userId,
            weekKey = weekKey,
            dayOfWeek = 2,
            slot = MealSlot.SNIADANIE.name,
            title = "Owsianka z jabłkiem i cynamonem",
            servings = 2,
            baseServings = 2,
            prepMinutes = 15,
            ingredients = listOf(
                IngredientItem("płatki owsiane", 100.0, "g", false),
                IngredientItem("mleko", 400.0, "ml", false),
                IngredientItem("jabłko", 2.0, "szt.", true),
                IngredientItem("cynamon", 1.0, "łyżeczka", false),
                IngredientItem("orzechy włoskie", 30.0, "g", true),
            ),
            recipe = "1. Płatki owsiane wsypać do garnka z mlekiem i gotować na małym ogniu przez ok. 7 minut.\n" +
                "2. Jabłka pokroić w kostkę, dodać pod koniec gotowania razem z cynamonem.\n" +
                "3. Przełożyć do miseczek i posypać posiekanymi orzechami."
        ),
        PlannedMeal(
            userId = userId,
            weekKey = weekKey,
            dayOfWeek = 2,
            slot = MealSlot.OBIAD.name,
            title = "Zupa pomidorowa z makaronem",
            servings = 4,
            baseServings = 4,
            prepMinutes = 40,
            ingredients = listOf(
                IngredientItem("passata pomidorowa", 700.0, "ml", true),
                IngredientItem("bulion warzywny", 1.0, "l", false),
                IngredientItem("makaron świderki", 250.0, "g", false),
                IngredientItem("śmietana 18%", 100.0, "ml", true),
                IngredientItem("bazylia świeża", 1.0, "garść", false),
            ),
            recipe = "1. Bulion zagotować, wlać passatę pomidorową i gotować przez 15 minut.\n" +
                "2. Makaron ugotować al dente w osobnym garnku.\n" +
                "3. Śmietanę zahartować kilkoma łyżkami gorącej zupy i wlać do garnka.\n" +
                "4. Doprawić solą, pieprzem i szczyptą cukru, podawać z makaronem i świeżą bazylią."
        ),

        // Środa
        PlannedMeal(
            userId = userId,
            weekKey = weekKey,
            dayOfWeek = 3,
            slot = MealSlot.OBIAD.name,
            title = "Pieczony łosoś z brokułami i ryżem",
            servings = 2,
            baseServings = 2,
            prepMinutes = 30,
            ingredients = listOf(
                IngredientItem("filet z łososia", 350.0, "g", true),
                IngredientItem("ryż jaśminowy", 150.0, "g", false),
                IngredientItem("brokuł", 1.0, "szt.", true),
                IngredientItem("cytryna", 1.0, "szt.", false),
                IngredientItem("oliwa z oliwek", 2.0, "łyżki", false),
            ),
            recipe = "1. Piekarnik nagrzać do 190°C.\n" +
                "2. Łososia skropić sokiem z cytryny i oliwą, doprawić solą oraz koperkiem. Piec 16–18 minut.\n" +
                "3. W tym czasie ugotować ryż oraz różyczki brokuła na parze lub w lekko osolonej wodzie."
        ),
        PlannedMeal(
            userId = userId,
            weekKey = weekKey,
            dayOfWeek = 3,
            slot = MealSlot.KOLACJA.name,
            title = "Sałatka grecka z grzankami",
            servings = 2,
            baseServings = 2,
            prepMinutes = 15,
            ingredients = listOf(
                IngredientItem("pomidor", 3.0, "szt.", true),
                IngredientItem("ogórek świeży", 1.0, "szt.", true),
                IngredientItem("ser feta", 150.0, "g", true),
                IngredientItem("oliwki czarne", 60.0, "g", false),
                IngredientItem("bagietka", 1.0, "szt.", true),
            ),
            recipe = "1. Warzywa pokroić w grubą kostkę, dodać oliwki i pokruszoną fetę.\n" +
                "2. Bagietkę pokroić w kromki i podpiec na suchej patelni na chrupiące grzanki.\n" +
                "3. Całość skropić oliwą z oregano i podawać od razu."
        ),

        // Piątek
        PlannedMeal(
            userId = userId,
            weekKey = weekKey,
            dayOfWeek = 5,
            slot = MealSlot.OBIAD.name,
            title = "Makaron z kurczakiem i szpinakiem",
            servings = 2,
            baseServings = 2,
            prepMinutes = 25,
            ingredients = listOf(
                IngredientItem("pierś z kurczaka", 300.0, "g", true),
                IngredientItem("makaron penne", 200.0, "g", false),
                IngredientItem("szpinak świeży", 150.0, "g", true),
                IngredientItem("czosnek", 2.0, "ząbki", false),
                IngredientItem("śmietanka 30%", 150.0, "ml", true),
            ),
            recipe = "1. Makaron ugotować al dente.\n" +
                "2. Kurczaka pokroić w kostkę, podsmażyć na złoto, dodać przeciśnięty czosnek.\n" +
                "3. Dorzucić szpinak, a gdy zwiędnie, wlać śmietankę i dusić 4 minuty.\n" +
                "4. Wymieszać sos z makaronem i podawać ze startym serem."
        )
    )

    fun starterRecipes(userId: String): List<SavedRecipe> =
        starterMealsForWeek(userId, "template").mapIndexed { index, meal ->
            SavedRecipe(
                userId = userId,
                title = meal.title,
                defaultSlot = meal.slot,
                baseServings = meal.baseServings,
                prepMinutes = meal.prepMinutes,
                ingredients = meal.ingredients.map { it.copy(missing = false) },
                recipe = meal.recipe,
                favorite = index == 1 || index == 4 // Kotlet Schabowy & Pomidorowa
            )
        }
}
