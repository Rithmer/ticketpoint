package ru.ticketpoint.android;

import android.app.Application;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import ru.ticketpoint.android.net.ApiProvider;

public final class TicketPointApp extends Application {
    private ApiProvider apiProvider;
    private ExecutorService fileExecutor;

    @Override
    public void onCreate() {
        super.onCreate();

        apiProvider = new ApiProvider(this, BuildConfig.API_BASE_URL);
        fileExecutor = Executors.newSingleThreadExecutor();
    }

    public ApiProvider api() {
        return apiProvider;
    }

    public ExecutorService fileExecutor() {
        return fileExecutor;
    }
}
