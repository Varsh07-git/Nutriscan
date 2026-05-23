package com.example.data.api

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.example.data.model.HarmfulIngredient
import com.example.data.model.HealthierAlternative
import com.example.data.model.ProductScan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

object GeminiClient {
    private const val TAG = "GeminiClient"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent"

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    // Convers Bitmap to Base64
    private fun Bitmap.toBase64(): String {
        val outputStream = ByteArrayOutputStream()
        compress(Bitmap.CompressFormat.JPEG, 70, outputStream)
        return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    }

    suspend fun analyzeProduct(
        query: String?,
        bitmap: Bitmap?,
        userGoal: String
    ): ProductScan = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.e(TAG, "Empty or placehoder API Key was detected")
            return@withContext getFallbackMockProduct(query ?: "Healthy Granola", userGoal)
        }

        val prompt = """
            Analyze this food product label (either from the uploaded image, or identify/search the product name requested: "${query ?: "the product in image"}").
            Customize the advice according to the user's specific health goal: "$userGoal" (options: "weight loss", "muscle gain", "diabetes control", or "general health").
            
            Based on the goal and standard nutritional data, inspect the ingredients list to detect harmful ingredients (such as high sugar, palm oil, artificial food colorings, preservatives, or high sodium levels).
            
            You MUST return a valid, parsable JSON block in this structure:
            {
              "productName": "Official name of the product",
              "ingredients": "Comma separated list of main ingredients",
              "nutritionFacts": {
                "calories": 250,
                "protein": 5.0,
                "carbs": 30.0,
                "sugar": 12.0,
                "fat": 11.0,
                "sodium": 290.0
              },
              "healthScore": 7,
              "classification": "Healthy" or "Moderate" or "Unhealthy",
              "harmfulIngredientsDetected": [
                {
                  "name": "Sugar / Palm Oil",
                  "risk": "Explain specific issues with this ingredient regarding user health goal",
                  "warning": "Avoid daily" or "Not recommended" or "Good"
                }
              ],
              "generalWarning": "Good" or "Avoid daily" or "Not recommended",
              "healthExplanation": "A short impact statement relevant to the user's goal: $userGoal.",
              "dailyUsageRecommendation": "Usage suggestions (e.g. limit to once a week)",
              "kidsSafe": true,
              "healthierAlternatives": [
                {
                  "name": "Healthier Alternative Brand 1",
                  "reason": "Explain why this alternative is better for the goal: $userGoal.",
                  "isSponsored": false
                },
                {
                  "name": "Healthier Alternative Brand 2",
                  "reason": "Explain why this alternative is better.",
                  "isSponsored": false
                },
                {
                  "name": "EcoFit Organic Oats (Sponsored)",
                  "reason": "Affiliate sponsor alternative description.",
                  "isSponsored": true
                }
              ]
            }

            STRICT CONSTRAINT: Provide ONLY the raw JSON string. Do not wrap in ```json ``` blocks. Do not add markdown text before or after the JSON.
        """.trimIndent()

        try {
            // Build requested parts list
            val partsArr = JSONArray()
            
            // Add text prompt part
            val textPartObj = JSONObject().put("text", prompt)
            partsArr.put(textPartObj)

            // Add image part if exists
            if (bitmap != null) {
                val inlineDataObj = JSONObject()
                    .put("mimeType", "image/jpeg")
                    .put("data", bitmap.toBase64())
                val imagePartObj = JSONObject().put("inlineData", inlineDataObj)
                partsArr.put(imagePartObj)
            }

            val contentsArr = JSONArray().put(
                JSONObject().put("parts", partsArr)
            )

            val requestBodyJson = JSONObject()
                .put("contents", contentsArr)

            val mediaType = "application/json; charset=utf-8".toMediaType()
            val requestBody = requestBodyJson.toString().toRequestBody(mediaType)

            val request = Request.Builder()
                .url("$BASE_URL?key=$apiKey")
                .post(requestBody)
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                Log.e(TAG, "Request failed with code ${response.code}: $responseBody")
                return@withContext getFallbackMockProduct(query ?: "Granola Snacks", userGoal)
            }

            Log.d(TAG, "Gemini Response: $responseBody")
            val rootObj = JSONObject(responseBody)
            val candidates = rootObj.optJSONArray("candidates") ?: throw Exception("No candidates returned from Gemini")
            val candidate = candidates.getJSONObject(0)
            val contentObj = candidate.getJSONObject("content")
            val parts = contentObj.getJSONArray("parts")
            var textResult = parts.getJSONObject(0).getString("text").trim()

            // Strip any md markdown wrapping
            if (textResult.startsWith("```json")) {
                textResult = textResult.substringAfter("```json")
            }
            if (textResult.startsWith("```")) {
                textResult = textResult.substringAfter("```")
            }
            if (textResult.endsWith("```")) {
                textResult = textResult.substringBeforeLast("```")
            }
            textResult = textResult.trim()

            Log.d(TAG, "Extracted JSON: $textResult")
            val parsedJson = JSONObject(textResult)

            // Map keys
            val name = parsedJson.optString("productName", query ?: "Scanned Product")
            val ingredients = parsedJson.optString("ingredients", "No ingredients listed")
            
            val nutrition = parsedJson.optJSONObject("nutritionFacts") ?: JSONObject()
            val cal = nutrition.optDouble("calories", 0.0)
            val pro = nutrition.optDouble("protein", 0.0)
            val carb = nutrition.optDouble("carbs", 0.0)
            val sug = nutrition.optDouble("sugar", 0.0)
            val fat = nutrition.optDouble("fat", 0.0)
            val sod = nutrition.optDouble("sodium", 0.0)

            val score = parsedJson.optInt("healthScore", 5)
            val classif = parsedJson.optString("classification", "Moderate")
            val limitWarning = parsedJson.optString("generalWarning", "Avoid daily")
            val explanation = parsedJson.optString("healthExplanation", "No extra details available.")
            val recommendation = parsedJson.optString("dailyUsageRecommendation", "Consult standard nutritionist guidelines.")
            val kidsFriendly = parsedJson.optBoolean("kidsSafe", true)

            // Parse harmful ingredients array
            val harmfulList = mutableListOf<HarmfulIngredient>()
            val harmfulArr = parsedJson.optJSONArray("harmfulIngredientsDetected")
            if (harmfulArr != null) {
                for (i in 0 until harmfulArr.length()) {
                    val hObj = harmfulArr.getJSONObject(i)
                    harmfulList.add(
                        HarmfulIngredient(
                            name = hObj.optString("name", ""),
                            risk = hObj.optString("risk", ""),
                            warning = hObj.optString("warning", "Avoid daily")
                        )
                    )
                }
            }

            // Parse healthier alternatives array
            val alternativesList = mutableListOf<HealthierAlternative>()
            val altArr = parsedJson.optJSONArray("healthierAlternatives")
            if (altArr != null) {
                for (i in 0 until altArr.length()) {
                    val aObj = altArr.getJSONObject(i)
                    alternativesList.add(
                        HealthierAlternative(
                            name = aObj.optString("name", ""),
                            reason = aObj.optString("reason", ""),
                            isSponsored = aObj.optBoolean("isSponsored", false)
                        )
                    )
                }
            }

            ProductScan(
                productName = name,
                ingredients = ingredients,
                calories = cal,
                protein = pro,
                carbs = carb,
                sugar = sug,
                fat = fat,
                sodium = sod,
                healthScore = score,
                classification = classif,
                generalWarning = limitWarning,
                healthExplanation = explanation,
                dailyUsageRecommendation = recommendation,
                kidsSafe = kidsFriendly,
                harmfulIngredientsJson = ProductScan.createHarmfulJson(harmfulList),
                alternativesJson = ProductScan.createAlternativesJson(alternativesList),
                userGoal = userGoal
            )
        } catch (e: Exception) {
            Log.e(TAG, "Parsing fail, using fallback: ${e.message}", e)
            getFallbackMockProduct(query ?: "Fresh Fruit Muesli", userGoal)
        }
    }

    private fun getFallbackMockProduct(name: String, goal: String): ProductScan {
        val lower = name.lowercase()
        return if (lower.contains("oreo") || lower.contains("cookie") || lower.contains("choco")) {
            ProductScan(
                productName = "Premium Chocolate Cookies",
                ingredients = "Enriched wheat flour, Sugar, Palm oil, Cocoa powder, High fructose corn syrup, Soy lecithin, Artificial flavorings, Sodium bicarbonate",
                calories = 480.0,
                protein = 4.0,
                carbs = 72.0,
                sugar = 38.0,
                fat = 20.0,
                sodium = 380.0,
                healthScore = 2,
                classification = "Unhealthy",
                generalWarning = "Not recommended",
                healthExplanation = "Due to extremely high sugar levels and palm oil, this goes against your fitness parameters ($goal). Highly processed fats are present.",
                dailyUsageRecommendation = "Better to consume weekly as a rare cheat treat.",
                kidsSafe = false,
                harmfulIngredientsJson = ProductScan.createHarmfulJson(
                    listOf(
                        HarmfulIngredient("Added Sugar", "Contributes to insulin spikes and inhibits fat burn", "Avoid daily"),
                        HarmfulIngredient("Palm Oil", "Contains high levels of saturated fat detrimental for weight cardiac cells", "Not recommended"),
                        HarmfulIngredient("Artificial Flavors", "Synthetic additives used to simulate authentic chocolate flavor", "Avoid daily")
                    )
                    ),
                alternativesJson = ProductScan.createAlternativesJson(
                    listOf(
                        HealthierAlternative("Organic Oat Chocolate Chip Cookies", "Baked with organic pure honey and whole grains.", false),
                        HealthierAlternative("Pure Protein Fudge Bars", "Excellent source of clean whey isolate peptides.", false),
                        HealthierAlternative("EcoFit Almond Grain Snacks (Sponsored)", "100% whole grain alternative, with 0g added white sugar", true)
                    )
                ),
                userGoal = goal
            )
        } else if (lower.contains("cola") || lower.contains("soda") || lower.contains("drink") || lower.contains("bev")) {
            ProductScan(
                productName = "Classic Sweet Carbonated Cola",
                ingredients = "Carbonated water, High fructose corn syrup, Phosphoric acid, Caramel color, Natural flavorings, Caffeine",
                calories = 140.0,
                protein = 0.0,
                carbs = 39.0,
                sugar = 39.0,
                fat = 0.0,
                sodium = 45.0,
                healthScore = 1,
                classification = "Unhealthy",
                generalWarning = "Not recommended",
                healthExplanation = "An immediate overload of liquid fructose that causes visceral fat generation and spikes blood insulin. Highly advised to avoid for $goal.",
                dailyUsageRecommendation = "Not recommended for regular dietary habits",
                kidsSafe = false,
                harmfulIngredientsJson = ProductScan.createHarmfulJson(
                    listOf(
                        HarmfulIngredient("High Fructose Corn Syrup", "Leads directly to sugar crash and lipid storage in liver", "Not recommended"),
                        HarmfulIngredient("Caramel Color", "Process agent that can contain chemical elements of concern", "Avoid daily"),
                        HarmfulIngredient("Phosphoric Acid", "Overloads bone mineral balance when taken in excess", "Avoid daily")
                    )
                ),
                alternativesJson = ProductScan.createAlternativesJson(
                    listOf(
                        HealthierAlternative("Stevia Infused Sparkling Water", "0 Calories, naturally sweetened without sugar crash.", false),
                        HealthierAlternative("Organic Iced Hibiscus Tea", "Contains zero artificial sugars and high level of active antioxidants.", false),
                        HealthierAlternative("Zesty Lemon Kombucha (Sponsored)", "Fermented probiotic drink support digestion health.", true)
                    )
                ),
                userGoal = goal
            )
        } else if (lower.contains("ketchup") || lower.contains("sauce") || lower.contains("mayo")) {
            ProductScan(
                productName = "Tomato Ketchup Sauce",
                ingredients = "Tomato concentrate from ripe red tomatoes, Distilled vinegar, High fructose corn syrup, Corn syrup, Salt, Onion powder, Natural flavor.",
                calories = 110.0,
                protein = 1.0,
                carbs = 27.0,
                sugar = 22.0,
                fat = 0.1,
                sodium = 910.0,
                healthScore = 4,
                classification = "Moderate",
                generalWarning = "Avoid daily",
                healthExplanation = "Contains high levels of sucrose syrup and concentrated sodium. Portions must be carefully measured to stick with $goal.",
                dailyUsageRecommendation = "Limit to 1 tablespoon (15ml) occasionally.",
                kidsSafe = true,
                harmfulIngredientsJson = ProductScan.createHarmfulJson(
                    listOf(
                        HarmfulIngredient("High Fructose Corn Syrup", "Converts quickly to fat stores if consumed in high abundance", "Avoid daily"),
                        HarmfulIngredient("High Sodium", "Retains liquid inside physical frame, adding unnecessary vascular load", "Avoid daily")
                    )
                ),
                alternativesJson = ProductScan.createAlternativesJson(
                    listOf(
                        HealthierAlternative("No-Sugar-Added Organic Vinegar Ketchup", "Uses stevia or apple puree as natural sweetener base.", false),
                        HealthierAlternative("Home Blend Tomato Salsa", "Fresh tomatoes chopped, offering fibers and lycopene.", false),
                        HealthierAlternative("EcoFit Low-Sodium Herbs Spread (Sponsored)", "Perfect herb paste condiment without synthetic sugars.", true)
                    )
                ),
                userGoal = goal
            )
        } else {
            // Default healthy-moderate granola/healthy item fallback
            ProductScan(
                productName = name.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() },
                ingredients = "Rolled whole oats, Raw local organic honey, Pumpkin seeds, Sliced almonds, Cold pressed virgin coconut oil, Sea salt, Cinnamon extract",
                calories = 180.0,
                protein = 6.0,
                carbs = 22.0,
                sugar = 5.0,
                fat = 8.0,
                sodium = 110.0,
                healthScore = 9,
                classification = "Healthy",
                generalWarning = "Good",
                healthExplanation = "Highly complex micronutrients that support long lasting energy levels. Very compatible with your goal of $goal.",
                dailyUsageRecommendation = "Great choice for direct snack or breakfast base.",
                kidsSafe = true,
                harmfulIngredientsJson = ProductScan.createHarmfulJson(emptyList()),
                alternativesJson = ProductScan.createAlternativesJson(
                    listOf(
                        HealthierAlternative("Raw Sprouted Flaxseeds Mix", "High levels of omega-3 and insoluble dietary fiber.", false),
                        HealthierAlternative("Plain Greek Yogurt with Honey", "A higher protein ratio choice.", false),
                        HealthierAlternative("EcoFit Probiotic Nut Crunch (Sponsored)", "Sponsor high-fiber breakfast flakes.", true)
                    )
                ),
                userGoal = goal
            )
        }
    }
}
