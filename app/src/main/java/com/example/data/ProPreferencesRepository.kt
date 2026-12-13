package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import com.example.domain.VlanRequirement
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.subnetHexDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "subnethex_prefs"
)

data class SavedVlsmPlan(
    val id: String,
    val name: String,
    val baseBlock: String,
    val requirements: List<VlanRequirement>,
    val savedAtMillis: Long
)

data class MissedQuizRecord(
    val prompt: String,
    val chosenAnswer: String,
    val correctAnswer: String,
    val explanationSteps: List<String>,
    val timestampMillis: Long
)

class ProPreferencesRepository(context: Context) {

    private val appContext = context.applicationContext
    private val dataStore = appContext.subnetHexDataStore

    private object Keys {
        val PRO_PURCHASED = booleanPreferencesKey("pro_purchased")
        val DEBUG_PREVIEW_PRO = booleanPreferencesKey("debug_preview_pro")
        val SAVED_VLSM_PLANS = stringPreferencesKey("saved_vlsm_plans_json")
        val MISSED_QUIZ_HISTORY = stringPreferencesKey("missed_quiz_history_json")
    }

    val isProPurchased: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[Keys.PRO_PURCHASED] ?: false
    }

    val isDebugPreviewPro: Flow<Boolean> = dataStore.data.map { prefs ->
        if (BuildConfig.DEBUG) prefs[Keys.DEBUG_PREVIEW_PRO] ?: false else false
    }

    val isProUnlocked: Flow<Boolean> = combine(isProPurchased, isDebugPreviewPro) { purchased, debugPreview ->
        purchased || (BuildConfig.DEBUG && debugPreview)
    }

    val savedVlsmPlans: Flow<List<SavedVlsmPlan>> = dataStore.data.map { prefs ->
        decodeVlsmPlans(prefs[Keys.SAVED_VLSM_PLANS])
    }

    val missedQuizRecords: Flow<List<MissedQuizRecord>> = dataStore.data.map { prefs ->
        decodeMissedRecords(prefs[Keys.MISSED_QUIZ_HISTORY])
    }

    suspend fun setProPurchased(purchased: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.PRO_PURCHASED] = purchased
        }
    }

    suspend fun setDebugPreviewPro(enabled: Boolean) {
        if (!BuildConfig.DEBUG) return
        dataStore.edit { prefs ->
            prefs[Keys.DEBUG_PREVIEW_PRO] = enabled
        }
    }

    suspend fun saveVlsmPlan(plan: SavedVlsmPlan) {
        dataStore.edit { prefs ->
            val current = decodeVlsmPlans(prefs[Keys.SAVED_VLSM_PLANS]).toMutableList()
            current.removeAll { it.id == plan.id }
            current.add(0, plan)
            prefs[Keys.SAVED_VLSM_PLANS] = encodeVlsmPlans(current.take(20))
        }
    }

    suspend fun deleteVlsmPlan(planId: String) {
        dataStore.edit { prefs ->
            val current = decodeVlsmPlans(prefs[Keys.SAVED_VLSM_PLANS])
                .filterNot { it.id == planId }
            prefs[Keys.SAVED_VLSM_PLANS] = encodeVlsmPlans(current)
        }
    }

    suspend fun recordMissedQuestions(records: List<MissedQuizRecord>) {
        if (records.isEmpty()) return
        dataStore.edit { prefs ->
            val current = decodeMissedRecords(prefs[Keys.MISSED_QUIZ_HISTORY]).toMutableList()
            val merged = (records + current).distinctBy { it.prompt }.take(25)
            prefs[Keys.MISSED_QUIZ_HISTORY] = encodeMissedRecords(merged)
        }
    }

    suspend fun clearMissedHistory() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.MISSED_QUIZ_HISTORY)
        }
    }

    private fun encodeVlsmPlans(plans: List<SavedVlsmPlan>): String {
        val arr = JSONArray()
        plans.forEach { plan ->
            val reqArr = JSONArray()
            plan.requirements.forEach { req ->
                reqArr.put(
                    JSONObject().apply {
                        put("id", req.id)
                        put("name", req.name)
                        put("requiredHosts", req.requiredHosts)
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", plan.id)
                    put("name", plan.name)
                    put("baseBlock", plan.baseBlock)
                    put("savedAtMillis", plan.savedAtMillis)
                    put("requirements", reqArr)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeVlsmPlans(json: String?): List<SavedVlsmPlan> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val reqArr = obj.getJSONArray("requirements")
                val reqs = (0 until reqArr.length()).map { j ->
                    val r = reqArr.getJSONObject(j)
                    VlanRequirement(
                        id = r.getString("id"),
                        name = r.getString("name"),
                        requiredHosts = r.getInt("requiredHosts")
                    )
                }
                SavedVlsmPlan(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    baseBlock = obj.getString("baseBlock"),
                    requirements = reqs,
                    savedAtMillis = obj.getLong("savedAtMillis")
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeMissedRecords(records: List<MissedQuizRecord>): String {
        val arr = JSONArray()
        records.forEach { rec ->
            val stepsArr = JSONArray()
            rec.explanationSteps.forEach { stepsArr.put(it) }
            arr.put(
                JSONObject().apply {
                    put("prompt", rec.prompt)
                    put("chosenAnswer", rec.chosenAnswer)
                    put("correctAnswer", rec.correctAnswer)
                    put("timestampMillis", rec.timestampMillis)
                    put("steps", stepsArr)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeMissedRecords(json: String?): List<MissedQuizRecord> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val stepsArr = obj.getJSONArray("steps")
                val steps = (0 until stepsArr.length()).map { j -> stepsArr.getString(j) }
                MissedQuizRecord(
                    prompt = obj.getString("prompt"),
                    chosenAnswer = obj.getString("chosenAnswer"),
                    correctAnswer = obj.getString("correctAnswer"),
                    explanationSteps = steps,
                    timestampMillis = obj.getLong("timestampMillis")
                )
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        @Volatile
        private var instance: ProPreferencesRepository? = null

        fun getInstance(context: Context): ProPreferencesRepository {
            return instance ?: synchronized(this) {
                instance ?: ProPreferencesRepository(context).also { instance = it }
            }
        }
    }
}
