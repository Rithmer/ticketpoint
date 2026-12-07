package ru.ticketpoint.android.model;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ApiModels {
    private ApiModels() {
    }

    public enum Role { ADMIN, MANAGER, USER, VIEWER }

    public enum BookingStatus { NEW, CONFIRMED, PAID, CANCELLED }

    public enum Priority { LOW, MEDIUM, HIGH }

    public enum ClientType { WEB, NATIVE }

    public enum BulkAction { ARCHIVE, RESTORE, SET_STATUS, ADD_TAG, REMOVE_TAG }

    public enum ImportMode { NEW_ONLY, UPSERT }

    public static final class LoginRequest {
        public final String login;
        public final String password;
        public final ClientType clientType = ClientType.NATIVE;

        public LoginRequest(String login, String password) {
            this.login = login;
            this.password = password;
        }
    }

    public static final class RefreshRequest {
        public final String refreshToken;

        public RefreshRequest(String refreshToken) {
            this.refreshToken = refreshToken;
        }
    }

    public static final class PasswordRequest {
        public final String currentPassword;
        public final String newPassword;

        public PasswordRequest(String currentPassword, String newPassword) {
            this.currentPassword = currentPassword;
            this.newPassword = newPassword;
        }
    }

    public static final class Tokens {
        public String accessToken;
        public String accessExpiresAt;
        public String refreshToken;
        public String refreshExpiresAt;
        public User user;
    }

    public static final class User {
        public String id;
        public String login;
        public String name;
        public Role role;
        public boolean enabled;
        public boolean passwordChangeRequired;
        public long version;

        public boolean isAdmin() {
            return role == Role.ADMIN;
        }

        public boolean isBuyer() {
            return role == Role.USER;
        }

        public boolean isStaff() {
            return role == Role.ADMIN || role == Role.MANAGER;
        }

        public boolean canEditBookings() {
            return role != null && role != Role.VIEWER;
        }
    }

    public static final class PageResponse<T> {
        public List<T> content;
        public int number;
        public int size;
        public long totalElements;
        public int totalPages;
        public boolean first;
        public boolean last;
    }

    public static final class Booking {
        public String id;
        public String ticketNumber;
        public Long customerId;
        public String customerName;
        public String eventId;
        public String eventTitle;
        public BookingStatus status;
        public BigDecimal price;
        public boolean vip;
        public String description;
        public Set<String> tags;
        public Priority priority;
        public boolean archived;
        public String createdAt;
        public String updatedAt;
        public long version;
    }

    public static final class BookingRequest {
        public String ticketNumber;
        public Long customerId;
        public String eventId;
        public BookingStatus status;
        public boolean vip;
        public String description;
        public Set<String> tags;
        public Long version;
    }

    public static final class Event {
        public String id;
        public String title;
        public String venue;
        public String startsAt;
        public BigDecimal price;
        public boolean active;
        public boolean available;
        public long version;
    }

    public static final class EventRequest {
        public String title;
        public String venue;
        public String startsAt;
        public BigDecimal price;
        public boolean active;
        public Long version;
    }

    public static final class Customer {
        public Long id;
        public String code;
        public String name;
    }

    public static final class Note {
        public String id;
        public String authorId;
        public String authorName;
        public String body;
        public boolean pinned;
        public String createdAt;
        public String updatedAt;
        public long version;
    }

    public static final class NoteRequest {
        public final String body;
        public final boolean pinned;
        public final Long version;

        public NoteRequest(String body, boolean pinned, Long version) {
            this.body = body;
            this.pinned = pinned;
            this.version = version;
        }
    }

    public static final class BulkRequest {
        public Set<String> ids;
        public BulkAction action;
        public BookingStatus status;
        public String tag;
    }

    public static final class BulkFailure {
        public String id;
        public String message;
    }

    public static final class BulkResult {
        public int requested;
        public int succeeded;
        public List<BulkFailure> failures;
    }

    public static final class RowError {
        public long row;
        public String message;
    }

    public static final class ImportPreview {
        public String previewId;
        public ImportMode mode;
        public int validRows;
        public int invalidRows;
        public List<RowError> errors;
        public String expiresAt;
    }

    public static final class ApplyImportRequest {
        public final String previewId;
        public final ImportMode mode;

        public ApplyImportRequest(String previewId, ImportMode mode) {
            this.previewId = previewId;
            this.mode = mode;
        }
    }

    public static final class ImportResult {
        public int succeeded;
        public List<RowError> errors;
    }

    public static final class Analytics {
        public long total;
        public long active;
        public long archived;
        public long vip;
        public BigDecimal averagePrice;
        public Map<String, Long> byEvent;
        public Map<String, Long> byStatus;
        public Map<String, Long> byPriority;
    }

    public static final class UserRequest {
        public String login;
        public String name;
        public Role role;
        public boolean enabled;
        public Long version;
    }

    public static final class NewUserRequest {
        public final UserRequest user;
        public final String temporaryPassword;

        public NewUserRequest(UserRequest user, String temporaryPassword) {
            this.user = user;
            this.temporaryPassword = temporaryPassword;
        }
    }

    public static final class ResetPasswordRequest {
        public final String temporaryPassword;

        public ResetPasswordRequest(String temporaryPassword) {
            this.temporaryPassword = temporaryPassword;
        }
    }

    public static final class Audit {
        public String id;
        public String actorId;
        public String actor;
        public String eventType;
        public String entityType;
        public String entityId;
        public String summary;
        public String correlationId;
        public String occurredAt;
    }

    public static final class ApiError {
        public int status;
        public String code;
        public String message;
        public String correlationId;
        public Map<String, String> fields;
    }
}
