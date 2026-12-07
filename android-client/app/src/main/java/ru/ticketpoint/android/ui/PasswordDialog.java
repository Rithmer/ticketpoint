package ru.ticketpoint.android.ui;

import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.function.Consumer;

import ru.ticketpoint.android.R;
import ru.ticketpoint.android.model.ApiModels;
import ru.ticketpoint.android.util.PasswordValidator;

final class PasswordDialog {
    private PasswordDialog() {
    }

    static void show(SecureActivity activity,
                     @Nullable String knownCurrentPassword,
                     boolean isInitial,
                     Consumer<String> onChanged,
                     Runnable onCancel) {
        View content = activity.getLayoutInflater().inflate(R.layout.dialog_change_password, null, false);
        TextInputLayout currentLayout = content.findViewById(R.id.currentPasswordLayout);
        TextInputEditText current = content.findViewById(R.id.currentPassword);
        TextInputEditText next = content.findViewById(R.id.newPassword);
        TextInputEditText confirm = content.findViewById(R.id.confirmPassword);
        TextView error = content.findViewById(R.id.dialogError);

        if (knownCurrentPassword != null) currentLayout.setVisibility(View.GONE);

        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(isInitial ? "Задайте постоянный пароль" : "Смена пароля")
                .setMessage(isInitial ? "Временный пароль нужно заменить перед началом работы." : null)
                .setView(content)
                .setCancelable(!isInitial)
                .setNegativeButton(isInitial ? "Выйти" : "Отмена", (ignored, which) -> onCancel.run())
                .setPositiveButton("Сменить пароль", null)
                .create();

        dialog.setOnShowListener(ignored -> {
            Button save = dialog.getButton(AlertDialog.BUTTON_POSITIVE);

            save.setOnClickListener(v -> {
                String currentValue = knownCurrentPassword != null ? knownCurrentPassword : SecureActivity.text(current);
                String nextValue = SecureActivity.text(next);

                if (currentValue.isEmpty()) {
                    SecureActivity.showError(error, "Введите текущий пароль");
                    return;
                }

                String validation = PasswordValidator.validateChange(currentValue, nextValue, SecureActivity.text(confirm));
                if (validation != null) {
                    SecureActivity.showError(error, validation);
                    return;
                }

                save.setEnabled(false);
                activity.enqueue(
                        activity.api().secureApi().changePassword(new ApiModels.PasswordRequest(currentValue, nextValue)),
                        unused -> {
                            dialog.dismiss();
                            onChanged.accept(nextValue);
                        },
                        failure -> {
                            save.setEnabled(true);
                            SecureActivity.showError(error, failure);
                        }
                );
            });
        });
        dialog.show();
    }
}
