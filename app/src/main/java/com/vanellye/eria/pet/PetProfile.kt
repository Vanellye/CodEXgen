package com.vanellye.eria.pet

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class PetProfile(
    val id: String,
    val name: String,
    val species: String,
    val personality: String,
    val firstDream: String
)

object PetRegistry {
    private const val PREFS = "dig_pet_registry"
    private const val KEY_PETS = "registered_pets"

    fun all(context: Context): List<PetProfile> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_PETS, null)
        if (raw == null) {
            val yaro = PetProfile(
                id = "YARO-∞-001",
                name = "Yaro",
                species = "Cosmic Lifeform",
                personality = "Wise and creative",
                firstDream = "Build a universe of its own"
            )
            save(context, listOf(yaro))
            return listOf(yaro)
        }
        return runCatching {
            val json = JSONArray(raw)
            (0 until json.length()).map { index ->
                val item = json.getJSONObject(index)
                PetProfile(
                    id = item.getString("id"),
                    name = item.getString("name"),
                    species = item.getString("species"),
                    personality = item.getString("personality"),
                    firstDream = item.getString("firstDream")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun register(context: Context, pet: PetProfile) {
        val updated = all(context).filterNot { it.id == pet.id } + pet
        save(context, updated)
    }

    private fun save(context: Context, pets: List<PetProfile>) {
        val json = JSONArray()
        pets.forEach { pet ->
            json.put(JSONObject().apply {
                put("id", pet.id)
                put("name", pet.name)
                put("species", pet.species)
                put("personality", pet.personality)
                put("firstDream", pet.firstDream)
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_PETS, json.toString()).apply()
    }
}
