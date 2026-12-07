package ru.ticketpoint.android.net;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.IOException;
import java.util.Set;

import okhttp3.Authenticator;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.Route;
import ru.ticketpoint.android.model.ApiModels;
import ru.ticketpoint.android.security.SessionManager;

public final class RefreshAuthenticator implements Authenticator {
    private static final Set<String> NON_RETRY_PATHS = Set.of(
            "/api/auth/login",
            "/api/auth/refresh",
            "/api/auth/logout",
            "/api/auth/password"
    );

    private final SessionManager session;
    private final TicketPointApi publicApi;

    public RefreshAuthenticator(SessionManager session, TicketPointApi publicApi) {
        this.session = session;
        this.publicApi = publicApi;
    }

    @Nullable
    @Override
    public Request authenticate(@Nullable Route route, @NonNull Response response) throws IOException {
        boolean isRetry = response.priorResponse() != null;
        boolean isAuthCall = NON_RETRY_PATHS.contains(response.request().url().encodedPath());
        if (isRetry || isAuthCall) return null;

        synchronized (session.refreshLock()) {
            String currentAccess = session.accessToken();
            String sentAuthorization = response.request().header("Authorization");

            boolean refreshedMeanwhile = currentAccess != null && !("Bearer " + currentAccess).equals(sentAuthorization);
            if (refreshedMeanwhile) return withToken(response.request(), currentAccess);

            String refreshToken = session.refreshToken();
            if (refreshToken == null) return null;

            retrofit2.Response<ApiModels.Tokens> refreshed = publicApi
                    .refresh(new ApiModels.RefreshRequest(refreshToken))
                    .execute();

            if (!refreshed.isSuccessful() || refreshed.body() == null) {
                session.clear();

                return null;
            }

            session.apply(refreshed.body());

            return withToken(response.request(), session.accessToken());
        }
    }

    private static Request withToken(Request request, String accessToken) {
        return request.newBuilder().header("Authorization", "Bearer " + accessToken).build();
    }
}
