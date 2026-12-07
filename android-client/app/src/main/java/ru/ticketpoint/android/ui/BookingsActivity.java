package ru.ticketpoint.android.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Set;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import ru.ticketpoint.android.R;
import ru.ticketpoint.android.model.ApiModels;
import ru.ticketpoint.android.ui.adapter.BookingAdapter;
import ru.ticketpoint.android.util.BookingFilter;
import ru.ticketpoint.android.util.CsvFiles;
import ru.ticketpoint.android.util.UiText;

public final class BookingsActivity extends SecureActivity {
    private static final int PAGE_SIZE = 20;
    private static final int MAX_SHOWN_ERRORS = 10;
    private static final MediaType CSV = MediaType.get("text/csv");

    private MaterialToolbar toolbar;
    private TextInputEditText search;
    private SwipeRefreshLayout swipe;
    private TextView emptyView;
    private TextView pageInfo;
    private View previous;
    private View next;
    private BookingAdapter adapter;

    private BookingFilter filter = BookingFilter.empty();
    private boolean isArchiveShown;
    private int page;
    private int totalPages;
    private ApiModels.ImportMode importMode = ApiModels.ImportMode.NEW_ONLY;

    private ActivityResultLauncher<String[]> openCsv;
    private ActivityResultLauncher<String> createCsv;

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        if (!requireSession()) return;

        setContentView(R.layout.activity_bookings);

        ApiModels.User user = currentUser();
        bindViews();
        configureToolbar(user);

        adapter = new BookingAdapter(user.isStaff(), this::openBooking, this::showSelection);
        RecyclerView list = findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        FloatingActionButton add = findViewById(R.id.add);
        add.setVisibility(user.canEditBookings() ? View.VISIBLE : View.GONE);
        add.setOnClickListener(v -> startActivity(new Intent(this, BookingEditActivity.class)));

        openCsv = registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
            if (uri != null) previewImport(uri);
        });
        createCsv = registerForActivityResult(new ActivityResultContracts.CreateDocument("text/csv"), uri -> {
            if (uri != null) exportTo(uri);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null && api().session().hasAccessToken()) load();
    }

    private void bindViews() {
        toolbar = findViewById(R.id.toolbar);
        search = findViewById(R.id.search);
        swipe = findViewById(R.id.swipe);
        emptyView = findViewById(R.id.empty);
        pageInfo = findViewById(R.id.pageInfo);
        previous = findViewById(R.id.previous);
        next = findViewById(R.id.next);

        findViewById(R.id.searchButton).setOnClickListener(v -> applySearch());
        search.setOnEditorActionListener((view, actionId, event) -> {
            applySearch();
            return true;
        });

        swipe.setOnRefreshListener(this::load);
        previous.setOnClickListener(v -> goToPage(page - 1));
        next.setOnClickListener(v -> goToPage(page + 1));
    }

    private void configureToolbar(ApiModels.User user) {
        toolbar.setNavigationOnClickListener(v -> finish());
        toolbar.inflateMenu(R.menu.menu_bookings);
        toolbar.getMenu().findItem(R.id.action_bulk).setVisible(user.isStaff());
        toolbar.getMenu().findItem(R.id.action_import).setVisible(user.isStaff());
        toolbar.setOnMenuItemClickListener(this::onMenuItem);
    }

    private boolean onMenuItem(MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.action_archive) {
            isArchiveShown = !item.isChecked();
            item.setChecked(isArchiveShown);
            toolbar.setTitle(isArchiveShown ? R.string.bookings_archive : R.string.bookings);
            goToPage(0);
            return true;
        }

        if (id == R.id.action_bulk) {
            showBulkActions();
            return true;
        }

        if (id == R.id.action_import) {
            chooseImportMode();
            return true;
        }

        if (id == R.id.action_export) {
            createCsv.launch("bookings-" + LocalDate.now() + ".csv");
            return true;
        }

        return false;
    }

    private void applySearch() {
        try {
            filter = BookingFilter.parse(text(search));
        } catch (IllegalArgumentException ex) {
            search.setError(ex.getMessage());
            return;
        }

        goToPage(0);
    }

    private void goToPage(int target) {
        boolean isOutOfRange = target < 0 || (target > 0 && target >= totalPages);
        if (isOutOfRange) return;

        page = target;
        load();
    }

    private void load() {
        swipe.setRefreshing(true);
        enqueue(
                api().secureApi().bookings(filter.toQuery(isArchiveShown), page, PAGE_SIZE, "createdAt", "desc"),
                this::showPage,
                failure -> {
                    swipe.setRefreshing(false);
                    errorDialog("Не удалось загрузить бронирования", failure);
                }
        );
    }

    private void showPage(ApiModels.PageResponse<ApiModels.Booking> result) {
        swipe.setRefreshing(false);

        page = result.number;
        totalPages = result.totalPages;
        adapter.submit(result.content);

        emptyView.setVisibility(result.content.isEmpty() ? View.VISIBLE : View.GONE);
        pageInfo.setText(getString(R.string.page_info, page + 1, Math.max(1, totalPages), result.totalElements));
        previous.setEnabled(!result.first);
        next.setEnabled(!result.last);
    }

    private void showSelection(int count) {
        toolbar.setSubtitle(count == 0 ? null : getString(R.string.selected_count, count));
    }

    private void openBooking(ApiModels.Booking booking) {
        Intent intent = new Intent(this, BookingDetailActivity.class);
        intent.putExtra(BookingDetailActivity.EXTRA_BOOKING_ID, booking.id);
        startActivity(intent);
    }

    private void showBulkActions() {
        Set<String> ids = adapter.selectedIds();
        if (ids.isEmpty()) {
            message("Отметьте бронирования флажками или долгим нажатием");
            return;
        }

        String[] actions = {"В архив", "Восстановить", "Изменить статус", "Добавить метку", "Удалить метку"};

        new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.bulk_title, ids.size()))
                .setItems(actions, (dialog, which) -> {
                    switch (which) {
                        case 0 -> runBulk(ids, ApiModels.BulkAction.ARCHIVE, null, null);
                        case 1 -> runBulk(ids, ApiModels.BulkAction.RESTORE, null, null);
                        case 2 -> chooseBulkStatus(ids);
                        case 3 -> askBulkTag(ids, ApiModels.BulkAction.ADD_TAG);
                        case 4 -> askBulkTag(ids, ApiModels.BulkAction.REMOVE_TAG);
                        default -> throw new IllegalStateException("Неизвестное действие " + which);
                    }
                })
                .show();
    }

    private void chooseBulkStatus(Set<String> ids) {
        ApiModels.BookingStatus[] statuses = ApiModels.BookingStatus.values();
        String[] labels = Arrays.stream(statuses).map(UiText::status).toArray(String[]::new);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Новый статус")
                .setItems(labels, (dialog, which) -> runBulk(ids, ApiModels.BulkAction.SET_STATUS, statuses[which], null))
                .show();
    }

    private void askBulkTag(Set<String> ids, ApiModels.BulkAction action) {
        View view = getLayoutInflater().inflate(R.layout.dialog_tag, null, false);
        EditText input = view.findViewById(R.id.tag);
        String title = action == ApiModels.BulkAction.ADD_TAG ? "Добавить метку" : "Удалить метку";

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setView(view)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Применить", (dialog, which) -> {
                    String tag = text(input).trim();
                    if (tag.isEmpty()) {
                        message("Метка не указана, операция не выполнена");
                        return;
                    }

                    runBulk(ids, action, null, tag);
                })
                .show();
    }

    private void runBulk(Set<String> ids,
                         ApiModels.BulkAction action,
                         @Nullable ApiModels.BookingStatus status,
                         @Nullable String tag) {
        ApiModels.BulkRequest request = new ApiModels.BulkRequest();
        request.ids = ids;
        request.action = action;
        request.status = status;
        request.tag = tag;

        swipe.setRefreshing(true);
        enqueue(
                api().secureApi().bulk(request),
                this::showBulkResult,
                failure -> {
                    swipe.setRefreshing(false);
                    errorDialog("Массовая операция не выполнена", failure);
                }
        );
    }

    private void showBulkResult(ApiModels.BulkResult result) {
        adapter.clearSelection();
        load();

        StringBuilder text = new StringBuilder()
                .append("Выбрано: ").append(result.requested)
                .append("\nУспешно: ").append(result.succeeded)
                .append("\nОшибок: ").append(result.failures.size());

        for (ApiModels.BulkFailure failure : result.failures.subList(0, Math.min(MAX_SHOWN_ERRORS, result.failures.size()))) {
            text.append("\n• ").append(failure.message);
        }

        errorDialog("Массовая операция выполнена", text.toString());
    }

    private void chooseImportMode() {
        String[] modes = {"Только новые билеты", "Новые и обновление по номеру билета"};

        new MaterialAlertDialogBuilder(this)
                .setTitle("Импорт CSV")
                .setItems(modes, (dialog, which) -> {
                    importMode = which == 0 ? ApiModels.ImportMode.NEW_ONLY : ApiModels.ImportMode.UPSERT;
                    openCsv.launch(new String[]{"text/csv", "text/comma-separated-values", "text/plain"});
                })
                .show();
    }

    private void previewImport(Uri uri) {
        swipe.setRefreshing(true);
        runInBackground(() -> {
            try {
                File file = CsvFiles.copyToCache(this, uri);
                runOnUiThread(() -> sendPreview(file));
            } catch (IOException ex) {
                runOnUiThread(() -> {
                    swipe.setRefreshing(false);
                    errorDialog("Не удалось прочитать файл", ex.getMessage());
                });
            }
        });
    }

    private void sendPreview(File file) {
        MultipartBody.Part part = MultipartBody.Part.createFormData("file", "bookings.csv", RequestBody.create(file, CSV));

        enqueue(
                api().secureApi().previewImport(importMode, part),
                preview -> {
                    deleteQuietly(file);
                    swipe.setRefreshing(false);
                    showImportPreview(preview);
                },
                failure -> {
                    deleteQuietly(file);
                    swipe.setRefreshing(false);
                    errorDialog("Проверка CSV не выполнена", failure);
                }
        );
    }

    private void showImportPreview(ApiModels.ImportPreview preview) {
        StringBuilder text = new StringBuilder()
                .append("Корректных строк: ").append(preview.validRows)
                .append("\nСтрок с ошибками: ").append(preview.invalidRows);

        for (ApiModels.RowError error : preview.errors.subList(0, Math.min(MAX_SHOWN_ERRORS, preview.errors.size()))) {
            text.append("\n• строка ").append(error.row).append(": ").append(error.message);
        }

        boolean canImport = preview.invalidRows == 0 && preview.validRows > 0;
        if (!canImport) text.append("\n\nИсправьте файл и загрузите его снова: импорт возможен только без ошибок.");

        MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(this)
                .setTitle("Предварительная проверка CSV")
                .setMessage(text.toString());

        if (canImport) {
            dialog.setNegativeButton("Отмена", null)
                    .setPositiveButton("Импортировать", (d, which) -> applyImport(preview));
        } else {
            dialog.setPositiveButton("Понятно", null);
        }

        dialog.show();
    }

    private void applyImport(ApiModels.ImportPreview preview) {
        swipe.setRefreshing(true);
        enqueue(
                api().secureApi().applyImport(new ApiModels.ApplyImportRequest(preview.previewId, preview.mode)),
                result -> {
                    String errors = result.errors.isEmpty() ? "" : getString(R.string.import_errors, result.errors.size());
                    message(getString(R.string.import_done, result.succeeded) + errors);
                    goToPage(0);
                },
                failure -> {
                    swipe.setRefreshing(false);
                    errorDialog("Импорт не выполнен", failure);
                }
        );
    }

    private void exportTo(Uri uri) {
        swipe.setRefreshing(true);
        enqueue(
                api().secureApi().exportBookings(filter.toQuery(isArchiveShown)),
                body -> runInBackground(() -> saveExport(uri, body)),
                failure -> {
                    swipe.setRefreshing(false);
                    errorDialog("Экспорт не выполнен", failure);
                }
        );
    }

    private void saveExport(Uri uri, ResponseBody body) {
        try (body) {
            CsvFiles.save(this, uri, body);
            runOnUiThread(() -> {
                swipe.setRefreshing(false);
                message("CSV сохранён");
            });
        } catch (IOException ex) {
            runOnUiThread(() -> {
                swipe.setRefreshing(false);
                errorDialog("Не удалось сохранить CSV", ex.getMessage());
            });
        }
    }

    private static void deleteQuietly(File file) {
        file.delete();
    }
}
