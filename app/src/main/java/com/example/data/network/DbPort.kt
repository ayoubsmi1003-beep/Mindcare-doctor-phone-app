package com.example.data.network

import org.json.JSONArray
import org.json.JSONObject

data class SelectOrder(
  val column: String,
  val ascending: Boolean = true,
)

data class SelectFilter(
  val column: String,
  val op: String,
  val value: Any?,
)

data class SelectSpec(
  val relation: String,
  val columns: List<String>,
  val filters: List<SelectFilter>? = null,
  val order: List<SelectOrder>? = null,
  val limit: Int? = null,
  val offset: Int? = null,
)

/**
 * Port d'accès unique vers le backend MindCare OS (`/api/auth/...`, `/api/db/select`, `/api/db/rpc`).
 * L'application Android ne parle jamais à PostgreSQL directement.
 */
interface DbPort {
  suspend fun checkHealth(): MindCareResult<Boolean>
  suspend fun signIn(email: String, password: String): MindCareResult<String>
  suspend fun getSession(): MindCareResult<String?>
  suspend fun signOut(): MindCareResult<Unit>
  suspend fun select(spec: SelectSpec): MindCareResult<JSONArray>
  suspend fun rpc(name: String, args: Map<String, Any?> = emptyMap()): MindCareResult<JSONArray>
  suspend fun rpcObject(name: String, args: Map<String, Any?> = emptyMap()): MindCareResult<JSONObject?>
}
