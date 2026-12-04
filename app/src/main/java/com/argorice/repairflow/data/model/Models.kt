package com.argorice.repairflow.data.model

import kotlinx.serialization.Serializable

// Wire models mirror the ASP.NET Core contracts. Enums travel as strings ("InProgress"),
// dates as ISO-8601 strings, money as plain numbers (USD).

@Serializable
enum class UserRole { Client, Technician, Manager }

@Serializable
enum class OrderStatus {
    New,
    Diagnostics,
    AwaitingEstimateApproval,
    InProgress,
    ReadyForPickup,
    Completed,
    Cancelled,
    ClientRejected,
}

@Serializable
enum class OrderPriority { Low, Normal, High }

@Serializable
enum class OrderItemType { Part, Labor }

@Serializable
data class UserDto(
    val id: String,
    val email: String,
    val fullName: String,
    val phone: String? = null,
    val role: UserRole,
    val isActive: Boolean = true,
    val createdAt: String? = null,
)

@Serializable
data class UserSummary(
    val id: String,
    val fullName: String,
    val email: String = "",
    val role: UserRole = UserRole.Client,
)

@Serializable
data class AuthResponse(
    val accessToken: String,
    val accessTokenExpiresAt: String,
    val user: UserDto,
)

@Serializable
data class LoginRequest(val email: String, val password: String)

@Serializable
data class RegisterRequest(val email: String, val password: String, val fullName: String, val phone: String?)

@Serializable
data class DemoLoginRequest(val role: UserRole)

@Serializable
data class PagedResult<T>(
    val items: List<T> = emptyList(),
    val page: Int = 1,
    val pageSize: Int = 20,
    val totalCount: Int = 0,
    val totalPages: Int = 0,
    val hasNext: Boolean = false,
)

@Serializable
data class OrderListItem(
    val id: String,
    val number: String,
    val deviceType: String,
    val brand: String,
    val model: String,
    val status: OrderStatus,
    val priority: OrderPriority = OrderPriority.Normal,
    val client: UserSummary,
    val technician: UserSummary? = null,
    val estimatedCost: Double? = null,
    val finalCost: Double? = null,
    val createdAt: String,
    val updatedAt: String,
    val completedAt: String? = null,
)

@Serializable
data class StatusOption(val status: OrderStatus)

@Serializable
data class OrderDetails(
    val id: String,
    val number: String,
    val deviceType: String,
    val brand: String,
    val model: String,
    val serialNumber: String? = null,
    val problemDescription: String,
    val status: OrderStatus,
    val priority: OrderPriority = OrderPriority.Normal,
    val client: UserSummary,
    val technician: UserSummary? = null,
    val estimatedCost: Double? = null,
    val finalCost: Double? = null,
    val estimateTotal: Double = 0.0,
    val itemsCount: Int = 0,
    val commentsCount: Int = 0,
    val attachmentsCount: Int = 0,
    val createdAt: String,
    val updatedAt: String,
    val completedAt: String? = null,
    val availableTransitions: List<StatusOption> = emptyList(),
    val canEdit: Boolean = false,
    val canManageEstimate: Boolean = false,
)

@Serializable
data class StatusHistoryEntry(
    val id: String,
    val fromStatus: OrderStatus? = null,
    val toStatus: OrderStatus,
    val changedBy: UserSummary,
    val comment: String? = null,
    val changedAt: String,
)

@Serializable
data class OrderItem(
    val id: String,
    val type: OrderItemType,
    val name: String,
    val quantity: Double,
    val unitPrice: Double,
    val total: Double,
)

@Serializable
data class Estimate(
    val items: List<OrderItem> = emptyList(),
    val partsTotal: Double = 0.0,
    val laborTotal: Double = 0.0,
    val total: Double = 0.0,
    val isEditable: Boolean = false,
    val awaitingApproval: Boolean = false,
)

@Serializable
data class SaveOrderItemRequest(val type: OrderItemType, val name: String, val quantity: Double, val unitPrice: Double)

@Serializable
data class RejectEstimateRequest(val reason: String?)

@Serializable
data class CommentDto(
    val id: String,
    val text: String,
    val isInternal: Boolean = false,
    val author: UserSummary,
    val createdAt: String,
)

@Serializable
data class CreateCommentRequest(val text: String, val isInternal: Boolean)

@Serializable
data class AttachmentDto(
    val id: String,
    val orderId: String,
    val fileName: String,
    val contentType: String,
    val sizeBytes: Long,
    val isImage: Boolean,
    val uploadedBy: UserSummary,
    val uploadedAt: String,
    val url: String,
)

@Serializable
data class CreateOrderRequest(
    val deviceType: String,
    val brand: String,
    val model: String,
    val serialNumber: String?,
    val problemDescription: String,
    val priority: OrderPriority?,
)

@Serializable
data class ChangeStatusRequest(val status: OrderStatus, val comment: String?)

@Serializable
data class AssignTechnicianRequest(val technicianId: String?)

@Serializable
data class StatusCount(val status: OrderStatus, val count: Int)

@Serializable
data class DailyCount(val date: String, val created: Int, val completed: Int)

@Serializable
data class TechnicianLoad(
    val technicianId: String,
    val fullName: String,
    val activeOrders: Int,
    val completedInPeriod: Int,
    val revenueInPeriod: Double,
)

@Serializable
data class DashboardSummary(
    val from: String,
    val to: String,
    val totalOrders: Int = 0,
    val openOrders: Int = 0,
    val overdueEstimates: Int = 0,
    val completedInPeriod: Int = 0,
    val revenueInPeriod: Double = 0.0,
    val averageRepairHours: Double? = null,
    val byStatus: List<StatusCount> = emptyList(),
    val daily: List<DailyCount> = emptyList(),
    val technicianLoad: List<TechnicianLoad> = emptyList(),
)

@Serializable
data class UpdateUserRequest(
    val role: UserRole? = null,
    val isActive: Boolean? = null,
    val fullName: String? = null,
    val phone: String? = null,
)

@Serializable
data class CreateUserRequest(
    val email: String,
    val password: String,
    val fullName: String,
    val phone: String?,
    val role: UserRole,
)

@Serializable
data class ChangePasswordRequest(val currentPassword: String, val newPassword: String)

@Serializable
data class UpdateProfileRequest(val fullName: String, val phone: String?)

@Serializable
data class ProblemDetails(
    val title: String? = null,
    val detail: String? = null,
    val status: Int? = null,
    val errors: Map<String, List<String>>? = null,
)

/** What happened to a request, as pushed by the SignalR hub. Parsed by hand: the hub may send enums as numbers. */
enum class OrderEventKind { StatusChanged, TechnicianAssigned, CommentAdded }

data class OrderEvent(
    val orderId: String,
    val number: String,
    val kind: OrderEventKind,
    val status: OrderStatus,
    val message: String?,
)
