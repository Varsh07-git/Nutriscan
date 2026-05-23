package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "product_scans")
data class ProductScan(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val productName: String,
    val ingredients: String,
    val calories: Double,
    val protein: Double,
    val carbs: Double,
    val sugar: Double,
    val fat: Double,
    val sodium: Double,
    val healthScore: Int, // 1 to 10
    val classification: String, // Healthy, Moderate, Unhealthy
    val generalWarning: String, // Good, Avoid daily, Not recommended
    val healthExplanation: String,
    val dailyUsageRecommendation: String,
    val kidsSafe: Boolean,
    val harmfulIngredientsJson: String, // List of HarmfulIngredient as JSON
    val alternativesJson: String, // List of HealthierAlternative as JSON
    val userGoal: String, // weight loss, muscle gain, diabetes control, general health
    val timestamp: Long = System.currentTimeMillis(),
    val imagePath: String? = null // local URI of taken photo
) {
    fun getHarmfulIngredientsList(): List<HarmfulIngredient> {
        return try {
            val list = mutableListOf<HarmfulIngredient>()
            val array = JSONArray(harmfulIngredientsJson)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    HarmfulIngredient(
                        name = obj.optString("name", ""),
                        risk = obj.optString("risk", ""),
                        warning = obj.optString("warning", "")
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun getAlternativesList(): List<HealthierAlternative> {
        return try {
            val list = mutableListOf<HealthierAlternative>()
            val array = JSONArray(alternativesJson)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    HealthierAlternative(
                        name = obj.optString("name", ""),
                        reason = obj.optString("reason", ""),
                        isSponsored = obj.optBoolean("isSponsored", false)
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    companion object {
        fun createHarmfulJson(list: List<HarmfulIngredient>): String {
            val array = JSONArray()
            list.forEach { item ->
                val obj = JSONObject()
                obj.put("name", item.name)
                obj.put("risk", item.risk)
                obj.put("warning", item.warning)
                array.put(obj)
            }
            return array.toString()
        }

        fun createAlternativesJson(list: List<HealthierAlternative>): String {
            val array = JSONArray()
            list.forEach { item ->
                val obj = JSONObject()
                obj.put("name", item.name)
                obj.put("reason", item.reason)
                obj.put("isSponsored", item.isSponsored)
                array.put(obj)
            }
            return array.toString()
        }
    }
}

data class HarmfulIngredient(
    val name: String,
    val risk: String,
    val warning: String // "Avoid daily", "Not recommended"
)

data class HealthierAlternative(
    val name: String,
    val reason: String,
    val isSponsored: Boolean = false
)
