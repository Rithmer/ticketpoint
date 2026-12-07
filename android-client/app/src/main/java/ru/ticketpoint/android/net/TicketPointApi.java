package ru.ticketpoint.android.net;

import java.util.List;
import java.util.Map;

import okhttp3.MultipartBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Headers;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.QueryMap;
import ru.ticketpoint.android.model.ApiModels;

public interface TicketPointApi {
    @POST("auth/login")
    Call<ApiModels.Tokens> login(@Body ApiModels.LoginRequest request);

    @POST("auth/refresh")
    Call<ApiModels.Tokens> refresh(@Body ApiModels.RefreshRequest request);

    @POST("auth/logout")
    Call<Void> logout(@Body ApiModels.RefreshRequest request);

    @POST("auth/password")
    Call<Void> changePassword(@Body ApiModels.PasswordRequest request);

    @GET("auth/me")
    Call<ApiModels.User> me();

    @GET("analytics/summary")
    Call<ApiModels.Analytics> analytics();

    @GET("bookings")
    Call<ApiModels.PageResponse<ApiModels.Booking>> bookings(
            @QueryMap Map<String, String> filter,
            @Query("page") int page,
            @Query("size") int size,
            @Query("sort") String sort,
            @Query("direction") String direction
    );

    @GET("bookings/{id}")
    Call<ApiModels.Booking> booking(@Path("id") String id);

    @POST("bookings")
    Call<ApiModels.Booking> createBooking(@Body ApiModels.BookingRequest request);

    @PUT("bookings/{id}")
    Call<ApiModels.Booking> updateBooking(@Path("id") String id, @Body ApiModels.BookingRequest request);

    @DELETE("bookings/{id}")
    Call<ApiModels.Booking> archiveBooking(@Path("id") String id);

    @POST("bookings/{id}/restore")
    Call<ApiModels.Booking> restoreBooking(@Path("id") String id);

    @Headers("X-Confirm-Delete: PERMANENTLY_DELETE")
    @DELETE("bookings/{id}/permanent")
    Call<Void> deleteBookingPermanently(@Path("id") String id);

    @POST("bookings/bulk")
    Call<ApiModels.BulkResult> bulk(@Body ApiModels.BulkRequest request);

    @GET("bookings/export")
    Call<ResponseBody> exportBookings(@QueryMap Map<String, String> filter);

    @Multipart
    @POST("bookings/import/preview")
    Call<ApiModels.ImportPreview> previewImport(
            @Query("mode") ApiModels.ImportMode mode,
            @Part MultipartBody.Part file
    );

    @POST("bookings/import/apply")
    Call<ApiModels.ImportResult> applyImport(@Body ApiModels.ApplyImportRequest request);

    @GET("bookings/{bookingId}/notes")
    Call<List<ApiModels.Note>> notes(@Path("bookingId") String bookingId);

    @POST("bookings/{bookingId}/notes")
    Call<ApiModels.Note> createNote(@Path("bookingId") String bookingId, @Body ApiModels.NoteRequest request);

    @PUT("bookings/{bookingId}/notes/{noteId}")
    Call<ApiModels.Note> updateNote(
            @Path("bookingId") String bookingId,
            @Path("noteId") String noteId,
            @Body ApiModels.NoteRequest request
    );

    @DELETE("bookings/{bookingId}/notes/{noteId}")
    Call<Void> deleteNote(@Path("bookingId") String bookingId, @Path("noteId") String noteId);

    @GET("events")
    Call<List<ApiModels.Event>> events();

    @POST("events")
    Call<ApiModels.Event> createEvent(@Body ApiModels.EventRequest request);

    @PUT("events/{id}")
    Call<ApiModels.Event> updateEvent(@Path("id") String id, @Body ApiModels.EventRequest request);

    @GET("customers")
    Call<List<ApiModels.Customer>> customers();

    @GET("admin/users")
    Call<ApiModels.PageResponse<ApiModels.User>> users(
            @Query("page") int page,
            @Query("size") int size,
            @Query("sort") String sort,
            @Query("direction") String direction
    );

    @POST("admin/users")
    Call<ApiModels.User> createUser(@Body ApiModels.NewUserRequest request);

    @PUT("admin/users/{id}")
    Call<ApiModels.User> updateUser(@Path("id") String id, @Body ApiModels.UserRequest request);

    @POST("admin/users/{id}/reset-password")
    Call<Void> resetUserPassword(@Path("id") String id, @Body ApiModels.ResetPasswordRequest request);

    @GET("admin/audit")
    Call<ApiModels.PageResponse<ApiModels.Audit>> audit(
            @Query("q") String query,
            @Query("page") int page,
            @Query("size") int size,
            @Query("sort") String sort,
            @Query("direction") String direction
    );
}
