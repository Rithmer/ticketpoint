package ru.ticketpoint.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;

import ru.ticketpoint.android.R;
import ru.ticketpoint.android.model.ApiModels;
import ru.ticketpoint.android.util.UiText;

public final class MainActivity extends SecureActivity {
    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        if (!requireSession()) return;

        setContentView(R.layout.activity_main);

        ApiModels.User user = currentUser();
        TextView userName = findViewById(R.id.userName);
        TextView userDetails = findViewById(R.id.userDetails);
        userName.setText(user.name);
        userDetails.setText(getString(R.string.user_details, user.login, UiText.role(user.role)));

        findViewById(R.id.dashboardButton).setOnClickListener(v -> open(DashboardActivity.class));
        findViewById(R.id.bookingsButton).setOnClickListener(v -> open(BookingsActivity.class));
        findViewById(R.id.eventsButton).setOnClickListener(v -> open(EventsActivity.class));
        findViewById(R.id.usersButton).setOnClickListener(v -> open(UsersActivity.class));
        findViewById(R.id.auditButton).setOnClickListener(v -> open(AuditActivity.class));
        findViewById(R.id.changePasswordButton).setOnClickListener(v -> changePassword());
        findViewById(R.id.logoutButton).setOnClickListener(v -> logout());

        int adminVisibility = user.isAdmin() ? View.VISIBLE : View.GONE;
        findViewById(R.id.usersButton).setVisibility(adminVisibility);
        findViewById(R.id.auditButton).setVisibility(adminVisibility);
    }

    private void open(Class<?> screen) {
        startActivity(new Intent(this, screen));
    }

    private void changePassword() {
        PasswordDialog.show(
                this,
                null,
                false,
                newPassword -> {
                    api().session().clear();
                    openLogin("Пароль изменён. Войдите с новым паролем.");
                },
                () -> { }
        );
    }

    private void logout() {
        String refreshToken = api().session().refreshToken();

        if (refreshToken == null) {
            finishLogout();
            return;
        }

        enqueue(
                api().secureApi().logout(new ApiModels.RefreshRequest(refreshToken)),
                unused -> finishLogout(),
                failure -> finishLogout()
        );
    }

    private void finishLogout() {
        api().session().clear();
        openLogin(null);
    }
}
