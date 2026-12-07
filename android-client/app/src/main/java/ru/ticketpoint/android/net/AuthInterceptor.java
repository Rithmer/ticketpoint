package ru.ticketpoint.android.net;

import androidx.annotation.NonNull;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;
import ru.ticketpoint.android.security.SessionManager;

public final class AuthInterceptor implements Interceptor {
    private static final Set<String> PUBLIC_AUTH_PATHS = Set.of("/api/auth/login", "/api/auth/refresh");

    private final SessionManager session;

    public AuthInterceptor(SessionManager session) {
        this.session = session;
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request original = chain.request();
        Request.Builder builder = original.newBuilder()
                .header("X-Correlation-ID", UUID.randomUUID().toString());

        String token = session.accessToken();
        boolean isPublic = PUBLIC_AUTH_PATHS.contains(original.url().encodedPath());

        if (token != null && !isPublic) {
            builder.header("Authorization", "Bearer " + token);
        }

        return chain.proceed(builder.build());
    }
}
