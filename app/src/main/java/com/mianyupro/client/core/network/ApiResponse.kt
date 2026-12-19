package com.mianyupro.client.core.network

import kotlinx.serialization.Serializable

@Serializable
data class ApiResponse<T>(
    val status: Int = 0,
    val msg: String = "",
    val data: T? = null,
    val code: String? = null,
)

class ApiException(
    val status: Int,
    override val message: String,
) : Exception(message)