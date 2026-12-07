package ru.ticketpoint.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.ticketpoint.android.R;
import ru.ticketpoint.android.model.ApiModels;
import ru.ticketpoint.android.net.ApiErrors;

public final class LoginActivity extends SecureActivity {
    private TextInputEditText login;
    private TextInputEditText password;
    private MaterialButton loginButton;
    private ProgressBar progress;
    private TextView error;
    private boolean isRestoring;

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_login);

        login = findViewById(R.id.login);
        password = findViewById(R.id.password);
        loginButton = findViewById(R.id.loginButton);
        progress = findViewById(R.id.progress);
        error = findViewById(R.id.error);

        loginButton.setOnClickListener(v -> login());
        password.setOnEditorActionListener((view, actionId, event) -> {
            login();
            return true;
        });

        String reason = getIntent().getStringExtra(EXTRA_LOGIN_MESSAGE);
        if (reason != null) showError(error, reason);
    }

    @Override
    protected void onStart() {
        super.onStart();

        boolean canRestore = !api().session().hasAccessToken() && api().session().hasRefreshToken();
        if (!isRestoring && canRestore) restoreSession();
    }

    private void login() {
        error.setVisibility(View.GONE);

        String loginValue = text(login).trim();
        String passwordValue = text(password);

        if (loginValue.isEmpty() || passwordValue.isEmpty()) {
            showError(error, "Введите логин и пароль");
            return;
        }

        signIn(loginValue, passwordValue);
    }

    private void signIn(String loginValue, String passwordValue) {
        setLoading(true);
        enqueue(
                api().publicApi().login(new ApiModels.LoginRequest(loginValue, passwordValue)),
                tokens -> {
                    setLoading(false);
                    password.setText("");
                    api().session().apply(tokens);
                    continueAfterAuthentication(passwordValue);
                },
                failure -> {
                    setLoading(false);
                    showError(error, failure);
                }
        );
    }

    private void restoreSession() {
        String refreshToken = api().session().refreshToken();
        if (refreshToken == null) return;

        isRestoring = true;
        setLoading(true);

        api().publicApi().refresh(new ApiModels.RefreshRequest(refreshToken)).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<ApiModels.Tokens> call, @NonNull Response<ApiModels.Tokens> response) {
                isRestoring = false;
                setLoading(false);

                if (response.isSuccessful() && response.body() != null) {
                    api().session().apply(response.body());
                    continueAfterAuthentication(null);
                    return;
                }

                boolean isRejected = response.code() == 400 || response.code() == 401;
                if (!isRejected) {
                    showError(error, ApiErrors.message(response));
                    return;
                }

                api().session().clear();
                showError(error, "Сеанс истёк. Войдите заново.");
            }

            @Override
            public void onFailure(@NonNull Call<ApiModels.Tokens> call, @NonNull Throwable failure) {
                isRestoring = false;
                setLoading(false);
                showError(error, ApiErrors.throwable(failure));
            }
        });
    }

    private void continueAfterAuthentication(@Nullable String knownPassword) {
        ApiModels.User user = api().session().user();

        if (!user.passwordChangeRequired) {
            openMain();
            return;
        }

        PasswordDialog.show(
                this,
                knownPassword,
                true,
                newPassword -> signIn(user.login, newPassword),
                this::logout
        );
    }

    private void logout() {
        String refreshToken = api().session().refreshToken();
        Runnable finish = () -> {
            api().session().clear();
            showError(error, "Вы вышли из аккаунта");
        };

        if (refreshToken == null) {
            finish.run();
            return;
        }

        enqueue(
                api().secureApi().logout(new ApiModels.RefreshRequest(refreshToken)),
                unused -> finish.run(),
                failure -> finish.run()
        );
    }

    private void openMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    private void setLoading(boolean isLoading) {
        progress.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        loginButton.setEnabled(!isLoading);
        loginButton.setText(isLoading ? R.string.login_progress : R.string.login);
        login.setEnabled(!isLoading);
        password.setEnabled(!isLoading);
    }
}
