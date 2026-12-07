package ru.ticketpoint.android.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import ru.ticketpoint.android.R;
import ru.ticketpoint.android.model.ApiModels;
import ru.ticketpoint.android.ui.adapter.SimpleListAdapter;
import ru.ticketpoint.android.util.PasswordValidator;
import ru.ticketpoint.android.util.UiText;

public final class UsersActivity extends SecureActivity {
    private static final int MAX_PAGE_SIZE = 100;
    private static final String LOGIN_PATTERN = "[a-zA-Z0-9][a-zA-Z0-9_.-]{2,39}";
    private static final ApiModels.Role[] ROLES = {
            ApiModels.Role.USER,
            ApiModels.Role.VIEWER,
            ApiModels.Role.MANAGER,
            ApiModels.Role.ADMIN
    };

    private final List<ApiModels.User> users = new ArrayList<>();
    private SimpleListAdapter<ApiModels.User> adapter;
    private EditText search;
    private SwipeRefreshLayout swipe;
    private TextView emptyView;

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        if (!requireSession()) return;

        if (!currentUser().isAdmin()) {
            message("Раздел доступен только администратору");
            finish();
            return;
        }

        setContentView(R.layout.activity_simple_list);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(R.string.users);
        toolbar.setNavigationOnClickListener(v -> finish());

        search = findViewById(R.id.search);
        search.setHint(R.string.users_search_hint);
        swipe = findViewById(R.id.swipe);
        emptyView = findViewById(R.id.empty);
        findViewById(R.id.searchButton).setOnClickListener(v -> render());
        swipe.setOnRefreshListener(this::load);

        View add = findViewById(R.id.add);
        add.setContentDescription(getString(R.string.user_new));
        add.setOnClickListener(v -> editUser(null));

        adapter = new SimpleListAdapter<>(this::editUser);
        RecyclerView list = findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        load();
    }

    private void load() {
        swipe.setRefreshing(true);
        enqueue(
                api().secureApi().users(0, MAX_PAGE_SIZE, "login", "asc"),
                result -> {
                    swipe.setRefreshing(false);
                    users.clear();
                    users.addAll(result.content);
                    render();
                },
                failure -> {
                    swipe.setRefreshing(false);
                    errorDialog("Не удалось загрузить пользователей", failure);
                }
        );
    }

    private void render() {
        String query = text(search).trim().toLowerCase(Locale.ROOT);
        List<SimpleListAdapter.Item<ApiModels.User>> rows = new ArrayList<>();

        for (ApiModels.User item : users) {
            boolean matches = item.login.contains(query) || item.name.toLowerCase(Locale.ROOT).contains(query);
            if (!matches) continue;

            String subtitle = item.login + " · " + UiText.role(item.role)
                    + (item.enabled ? "" : " · отключён")
                    + (item.passwordChangeRequired ? " · временный пароль" : "");
            rows.add(new SimpleListAdapter.Item<>(item.name, subtitle, item));
        }

        adapter.submit(rows);
        emptyView.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void editUser(@Nullable ApiModels.User existing) {
        View view = getLayoutInflater().inflate(R.layout.dialog_user, null, false);
        EditText login = view.findViewById(R.id.userLogin);
        EditText name = view.findViewById(R.id.userName);
        EditText temporaryPassword = view.findViewById(R.id.userTemporaryPassword);
        Spinner role = view.findViewById(R.id.userRole);
        CheckBox enabled = view.findViewById(R.id.userEnabled);
        TextView error = view.findViewById(R.id.userError);

        String[] roleLabels = Arrays.stream(ROLES).map(UiText::role).toArray(String[]::new);
        ArrayAdapter<String> roleAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, roleLabels);
        roleAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        role.setAdapter(roleAdapter);
        enabled.setChecked(true);

        if (existing != null) {
            login.setText(existing.login);
            name.setText(existing.name);
            role.setSelection(Arrays.asList(ROLES).indexOf(existing.role));
            enabled.setChecked(existing.enabled);
            view.findViewById(R.id.userTemporaryPasswordLayout).setVisibility(View.GONE);
        }

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
                .setTitle(existing == null ? R.string.user_new : R.string.user_edit)
                .setView(view)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Сохранить", null);
        if (existing != null) builder.setNeutralButton("Сбросить пароль", null);

        AlertDialog dialog = builder.create();
        dialog.setOnShowListener(ignored -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                ApiModels.UserRequest request = new ApiModels.UserRequest();
                request.login = text(login).trim();
                request.name = text(name).trim();
                request.role = ROLES[role.getSelectedItemPosition()];
                request.enabled = enabled.isChecked();
                request.version = existing == null ? null : existing.version;

                saveUser(dialog, existing, request, text(temporaryPassword), error);
            });

            if (existing != null) {
                dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> resetPassword(existing));
            }
        });
        dialog.show();
    }

    private void saveUser(AlertDialog dialog,
                          @Nullable ApiModels.User existing,
                          ApiModels.UserRequest request,
                          String temporaryPassword,
                          TextView error) {
        if (!request.login.matches(LOGIN_PATTERN)) {
            showError(error, "Логин: от 3 до 40 латинских букв, цифр, точек, дефисов или подчёркиваний");
            return;
        }

        if (request.name.isEmpty()) {
            showError(error, "Укажите имя пользователя");
            return;
        }

        String passwordError = existing == null ? PasswordValidator.validate(temporaryPassword) : null;
        if (passwordError != null) {
            showError(error, passwordError);
            return;
        }

        Button save = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        save.setEnabled(false);

        enqueue(
                existing == null
                        ? api().secureApi().createUser(new ApiModels.NewUserRequest(request, temporaryPassword))
                        : api().secureApi().updateUser(existing.id, request),
                saved -> {
                    dialog.dismiss();
                    message(existing == null ? "Пользователь создан" : "Изменения сохранены");
                    load();
                },
                failure -> {
                    save.setEnabled(true);
                    showError(error, failure);
                }
        );
    }

    private void resetPassword(ApiModels.User target) {
        View view = getLayoutInflater().inflate(R.layout.dialog_reset_password, null, false);
        EditText password = view.findViewById(R.id.resetPassword);
        EditText confirmation = view.findViewById(R.id.resetPasswordConfirm);
        TextView error = view.findViewById(R.id.resetPasswordError);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle("Сброс пароля")
                .setMessage(target.name + " · " + target.login)
                .setView(view)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Сбросить", null)
                .create();

        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String value = text(password);
            String validation = PasswordValidator.validate(value);

            if (validation == null && !value.equals(text(confirmation))) validation = "Пароли не совпадают";
            if (validation != null) {
                showError(error, validation);
                return;
            }

            sendReset(dialog, target, value, error);
        }));
        dialog.show();
    }

    private void sendReset(AlertDialog dialog, ApiModels.User target, String password, TextView error) {
        Button reset = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        reset.setEnabled(false);

        enqueue(
                api().secureApi().resetUserPassword(target.id, new ApiModels.ResetPasswordRequest(password)),
                unused -> {
                    dialog.dismiss();
                    message("Временный пароль выдан");
                    load();
                },
                failure -> {
                    reset.setEnabled(true);
                    showError(error, failure);
                }
        );
    }
}
