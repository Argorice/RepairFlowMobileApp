package com.argorice.repairflow.data.network

import com.argorice.repairflow.data.model.AssignTechnicianRequest
import com.argorice.repairflow.data.model.AttachmentDto
import com.argorice.repairflow.data.model.AuthResponse
import com.argorice.repairflow.data.model.ChangePasswordRequest
import com.argorice.repairflow.data.model.ChangeStatusRequest
import com.argorice.repairflow.data.model.CommentDto
import com.argorice.repairflow.data.model.CreateCommentRequest
import com.argorice.repairflow.data.model.CreateOrderRequest
import com.argorice.repairflow.data.model.CreateUserRequest
import com.argorice.repairflow.data.model.DashboardSummary
import com.argorice.repairflow.data.model.DemoLoginRequest
import com.argorice.repairflow.data.model.Estimate
import com.argorice.repairflow.data.model.LoginRequest
import com.argorice.repairflow.data.model.OrderDetails
import com.argorice.repairflow.data.model.OrderItem
import com.argorice.repairflow.data.model.OrderListItem
import com.argorice.repairflow.data.model.OrderPriority
import com.argorice.repairflow.data.model.OrderStatus
import com.argorice.repairflow.data.model.PagedResult
import com.argorice.repairflow.data.model.RegisterRequest
import com.argorice.repairflow.data.model.RejectEstimateRequest
import com.argorice.repairflow.data.model.SaveOrderItemRequest
import com.argorice.repairflow.data.model.StatusHistoryEntry
import com.argorice.repairflow.data.model.UpdateProfileRequest
import com.argorice.repairflow.data.model.UpdateUserRequest
import com.argorice.repairflow.data.model.UserDto
import com.argorice.repairflow.data.model.UserRole
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface RepairFlowApi {

    // Auth
    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @POST("api/auth/register")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    @POST("api/auth/demo")
    suspend fun demo(@Body body: DemoLoginRequest): AuthResponse

    @POST("api/auth/logout")
    suspend fun logout(): Response<Unit>

    // Requests
    @GET("api/orders")
    suspend fun orders(
        @Query("status") status: OrderStatus? = null,
        @Query("priority") priority: OrderPriority? = null,
        @Query("search") search: String? = null,
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 20,
        @Query("sort") sort: String? = null,
    ): PagedResult<OrderListItem>

    @GET("api/orders/{id}")
    suspend fun order(@Path("id") id: String): OrderDetails

    @POST("api/orders")
    suspend fun createOrder(@Body body: CreateOrderRequest): OrderDetails

    @POST("api/orders/{id}/status")
    suspend fun changeStatus(@Path("id") id: String, @Body body: ChangeStatusRequest): OrderDetails

    @POST("api/orders/{id}/assign")
    suspend fun assign(@Path("id") id: String, @Body body: AssignTechnicianRequest): OrderDetails

    @GET("api/orders/{id}/history")
    suspend fun history(@Path("id") id: String): List<StatusHistoryEntry>

    // Estimate
    @GET("api/orders/{id}/items")
    suspend fun estimate(@Path("id") id: String): Estimate

    @POST("api/orders/{id}/items")
    suspend fun addItem(@Path("id") id: String, @Body body: SaveOrderItemRequest): OrderItem

    @PUT("api/orders/{id}/items/{itemId}")
    suspend fun updateItem(
        @Path("id") id: String,
        @Path("itemId") itemId: String,
        @Body body: SaveOrderItemRequest,
    ): OrderItem

    @DELETE("api/orders/{id}/items/{itemId}")
    suspend fun deleteItem(@Path("id") id: String, @Path("itemId") itemId: String): Response<Unit>

    // expectedTotal is the total the customer saw; the server answers 409 if the estimate has changed since.
    @POST("api/orders/{id}/estimate/approve")
    suspend fun approveEstimate(
        @Path("id") id: String,
        @Query("expectedTotal") expectedTotal: String? = null,
    ): OrderDetails

    @POST("api/orders/{id}/estimate/reject")
    suspend fun rejectEstimate(@Path("id") id: String, @Body body: RejectEstimateRequest): OrderDetails

    // Conversation
    @GET("api/orders/{id}/comments")
    suspend fun comments(@Path("id") id: String): List<CommentDto>

    @POST("api/orders/{id}/comments")
    suspend fun addComment(@Path("id") id: String, @Body body: CreateCommentRequest): CommentDto

    // Files
    @GET("api/orders/{id}/attachments")
    suspend fun attachments(@Path("id") id: String): List<AttachmentDto>

    @Multipart
    @POST("api/orders/{id}/attachments")
    suspend fun upload(@Path("id") id: String, @Part file: MultipartBody.Part): AttachmentDto

    @DELETE("api/attachments/{id}")
    suspend fun deleteAttachment(@Path("id") id: String): Response<Unit>

    // Dashboard
    @GET("api/dashboard/summary")
    suspend fun dashboard(@Query("from") from: String?, @Query("to") to: String?): DashboardSummary

    // People
    @GET("api/users")
    suspend fun users(@Query("role") role: UserRole? = null, @Query("search") search: String? = null): List<UserDto>

    @POST("api/users")
    suspend fun createUser(@Body body: CreateUserRequest): UserDto

    @PATCH("api/users/{id}")
    suspend fun updateUser(@Path("id") id: String, @Body body: UpdateUserRequest): UserDto

    @PUT("api/users/me")
    suspend fun updateProfile(@Body body: UpdateProfileRequest): UserDto

    @POST("api/users/me/password")
    suspend fun changePassword(@Body body: ChangePasswordRequest): Response<Unit>
}
