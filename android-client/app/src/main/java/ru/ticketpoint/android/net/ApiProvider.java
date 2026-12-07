package ru.ticketpoint.android.net;

import android.content.Context;

import java.net.URI;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import ru.ticketpoint.android.BuildConfig;
import ru.ticketpoint.android.security.EncryptedTokenStore;
import ru.ticketpoint.android.security.SessionManager;

public final class ApiProvider {
    private static final Set<String> DEBUG_HTTP_HOSTS = Set.of("10.0.2.2", "localhost", "127.0.0.1");
    private static final int CONNECT_TIMEOUT_SECONDS = 10;
    private static final int IO_TIMEOUT_SECONDS = 30;

    private final SessionManager session;
    private final TicketPointApi publicApi;
    private final TicketPointApi secureApi;

    public ApiProvider(Context context, String baseUrl) {
        String normalized = validateBaseUrl(baseUrl);

        session = new SessionManager(new EncryptedTokenStore(context.getApplicationContext()));

        OkHttpClient publicClient = baseClient().build();
        publicApi = retrofit(normalized, publicClient);

        OkHttpClient secureClient = baseClient()
                .addInterceptor(new AuthInterceptor(session))
                .authenticator(new RefreshAuthenticator(session, publicApi))
                .build();
        secureApi = retrofit(normalized, secureClient);
    }

    public TicketPointApi publicApi() {
        return publicApi;
    }

    public TicketPointApi secureApi() {
        return secureApi;
    }

    public SessionManager session() {
        return session;
    }

    private static OkHttpClient.Builder baseClient() {
        return new OkHttpClient.Builder()
                .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .readTimeout(IO_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .writeTimeout(IO_TIMEOUT_SECONDS, TimeUnit.SECONDS);
    }

    private static TicketPointApi retrofit(String baseUrl, OkHttpClient client) {
        return new Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(TicketPointApi.class);
    }

    private static String validateBaseUrl(String value) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("API_BASE_URL не задан");

        String normalized = value.endsWith("/") ? value : value + "/";
        URI uri = URI.create(normalized);
        boolean isHttp = "http".equalsIgnoreCase(uri.getScheme());
        String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);

        if (!BuildConfig.DEBUG && !"https".equalsIgnoreCase(uri.getScheme())) {
            throw new IllegalArgumentException("Release-сборка должна обращаться к API по HTTPS: " + normalized);
        }

        if (isHttp && !DEBUG_HTTP_HOSTS.contains(host)) {
            throw new IllegalArgumentException("HTTP без TLS разрешён только для эмулятора и localhost: " + normalized);
        }

        return normalized;
    }
}
