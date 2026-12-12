package com.example.data.model

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

object CustomerProfileStore {
    private const val PREFS_NAME = "maxtrack_customer_profiles"
    private const val KEY_ACTIVE_PHONE = "active_customer_phone"
    private const val KEY_PROFILES_JSON = "customer_profiles_json"

    private val _activePhone = MutableStateFlow("")
    val activePhoneFlow: StateFlow<String> = _activePhone.asStateFlow()

    private val _localProfiles = MutableStateFlow<List<UserProfileRecord>>(emptyList())
    val localProfilesFlow: StateFlow<List<UserProfileRecord>> = _localProfiles.asStateFlow()

    fun init(context: Context?) {
        if (context == null) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedPhone = prefs.getString(KEY_ACTIVE_PHONE, "").orEmpty()
        val rawJson = prefs.getString(KEY_PROFILES_JSON, "").orEmpty()
        _activePhone.value = normalizePhone10(savedPhone)
        if (rawJson.isNotBlank()) {
            _localProfiles.value = decodeProfiles(rawJson)
        }
    }

    fun normalizePhone10(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return if (digits.length >= 10) digits.takeLast(10) else digits
    }

    fun profileDocId(phone: String): String {
        val digits = normalizePhone10(phone)
        return if (digits.length == 10) "cust_$digits" else UserRole.CUSTOMER.docId
    }

    fun saveActivePhone(context: Context?, phone: String) {
        val clean = normalizePhone10(phone)
        if (clean.isEmpty()) return
        _activePhone.value = clean
        context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putString(KEY_ACTIVE_PHONE, clean)
            ?.apply()
    }

    fun upsertLocalProfile(context: Context?, record: UserProfileRecord): List<UserProfileRecord> {
        val cleanPhone = normalizePhone10(record.phone)
        val id = record.id.ifBlank { profileDocId(cleanPhone) }
        val normalized = record.copy(
            id = id,
            role = UserRole.CUSTOMER.name,
            phone = cleanPhone.ifBlank { record.phone }
        )
        val next = (listOf(normalized) + _localProfiles.value.filterNot {
            it.id == id || (cleanPhone.length == 10 && normalizePhone10(it.phone) == cleanPhone)
        }).take(25)
        _localProfiles.value = next
        if (cleanPhone.length == 10) {
            _activePhone.value = cleanPhone
        }
        context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putString(KEY_ACTIVE_PHONE, _activePhone.value)
            ?.putString(KEY_PROFILES_JSON, encodeProfiles(next))
            ?.apply()
        return next
    }

    fun resolveActiveCustomer(
        remoteProfiles: List<UserProfileRecord>,
        activePhone: String = _activePhone.value
    ): UserProfileRecord? {
        val merged = linkedMapOf<String, UserProfileRecord>()
        _localProfiles.value.forEach { p ->
            merged[normalizePhone10(p.phone).ifBlank { p.id }] = p
        }
        remoteProfiles.filter { it.resolvedRole() == UserRole.CUSTOMER }.forEach { p ->
            merged[normalizePhone10(p.phone).ifBlank { p.id }] = p
        }
        val all = merged.values.toList()
        val clean = normalizePhone10(activePhone)
        if (clean.length == 10) {
            all.firstOrNull { normalizePhone10(it.phone) == clean }?.let { return it }
        }
        return all.firstOrNull { normalizePhone10(it.phone).length == 10 } ?: all.firstOrNull()
    }

    fun clearForTest(context: Context? = null) {
        _activePhone.value = ""
        _localProfiles.value = emptyList()
        context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)?.edit()?.clear()?.commit()
    }

    private fun encodeProfiles(list: List<UserProfileRecord>): String {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("workspaceId", p.workspaceId)
                    put("role", p.role)
                    put("fullName", p.fullName)
                    put("phone", p.phone)
                    put("email", p.email)
                    put("addressOrBranch", p.addressOrBranch)
                    put("badgeOrLicense", p.badgeOrLicense)
                    put("assignedVehicleReg", p.assignedVehicleReg)
                    put("photoUri", p.photoUri)
                    put("notes", p.notes)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeProfiles(raw: String): List<UserProfileRecord> = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    UserProfileRecord(
                        id = obj.optString("id"),
                        workspaceId = obj.optString("workspaceId"),
                        role = obj.optString("role", UserRole.CUSTOMER.name),
                        fullName = obj.optString("fullName"),
                        phone = obj.optString("phone"),
                        email = obj.optString("email"),
                        addressOrBranch = obj.optString("addressOrBranch"),
                        badgeOrLicense = obj.optString("badgeOrLicense"),
                        assignedVehicleReg = obj.optString("assignedVehicleReg"),
                        photoUri = obj.optString("photoUri"),
                        notes = obj.optString("notes")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}
