package ru.ticketpoint.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.function.Consumer;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.ticketpoint.android.TicketPointApp;
import ru.ticketpoint.android.model.ApiModels;
import ru.ticketpoint.android.net.ApiErrors;
import ru.ticketpoint.android.net.ApiProvider;

public abstract class SecureActivity extends AppCompatActivity {
    public static final String EXTRA_LOGIN_MESSAGE = "login_message";
    private static final String PASSWORD_PATH = "/api/auth/password";

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    }

    protected final ApiProvider api() {
        return ((TicketPointApp) getApplication()).api();
    }

    protected final ApiModels.User currentUser() {
        return api().session().user();
    }

    protected final boolean requireSession() {
        if (api().session().hasAccessToken() && currentUser() != null) return true;

        openLogin(null);

        return false;
    }

    protected final void openLogin(@Nullable String reason) {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        if (reason != null) intent.putExtra(EXTRA_LOGIN_MESSAGE, reason);

        startActivity(intent);
        finish();
    }

    protected final void message(String text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }

    protected final void errorDialog(String title, String text) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(text)
                .setPositiveButton("Понятно", null)
                .show();
    }

    protected final <T> void enqueue(Call<T> call, Consumer<T> onSuccess, Consumer<String> onFailure) {
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<T> source, @NonNull Response<T> response) {
                if (isFinishing() || isDestroyed()) return;

                if (response.isSuccessful()) {
                    onSuccess.accept(response.body());
                    return;
                }

                String text = ApiErrors.message(response);
                boolean isLoginScreen = SecureActivity.this instanceof LoginActivity;
                boolean isWrongPassword = PASSWORD_PATH.equals(source.request().url().encodedPath());
                boolean isSessionLost = response.code() == 401 && !isLoginScreen && !isWrongPassword;

                if (isSessionLost) {
                    api().session().clear();
                    openLogin("Сеанс завершён. Войдите заново.");
                    return;
                }

                onFailure.accept(text);
            }

            @Override
            public void onFailure(@NonNull Call<T> source, @NonNull Throwable error) {
                if (isFinishing() || isDestroyed()) return;

                onFailure.accept(ApiErrors.throwable(error));
            }
        });
    }

    protected final void runInBackground(Runnable task) {
        ((TicketPointApp) getApplication()).fileExecutor().execute(task);
    }

    protected static String text(TextView view) {
        return view.getText() == null ? "" : view.getText().toString();
    }

    protected static void showError(TextView view, String text) {
        view.setText(text);
        view.setVisibility(View.VISIBLE);
    }

    @Nullable
    protected static String nullable(String value) {
        String trimmed = value == null ? "" : value.trim();

        return trimmed.isEmpty() ? null : trimmed;
    }
}
