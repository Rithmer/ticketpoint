package ru.ticketpoint.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

import retrofit2.Call;
import ru.ticketpoint.android.R;
import ru.ticketpoint.android.model.ApiModels;
import ru.ticketpoint.android.ui.adapter.NoteAdapter;
import ru.ticketpoint.android.util.UiText;

public final class BookingDetailActivity extends SecureActivity {
    public static final String EXTRA_BOOKING_ID = "booking_id";

    private String bookingId;
    private ApiModels.Booking booking;
    private ApiModels.User user;

    private MaterialToolbar toolbar;
    private TextView details;
    private TextView statusBadge;
    private MaterialButton edit;
    private MaterialButton archive;
    private MaterialButton deletePermanently;
    private TextView notesEmpty;
    private NoteAdapter noteAdapter;

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        if (!requireSession()) return;

        bookingId = getIntent().getStringExtra(EXTRA_BOOKING_ID);
        if (bookingId == null) throw new IllegalStateException("BookingDetailActivity открыта без " + EXTRA_BOOKING_ID);

        setContentView(R.layout.activity_booking_detail);
        user = currentUser();

        toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        details = findViewById(R.id.details);
        statusBadge = findViewById(R.id.statusBadge);
        edit = findViewById(R.id.edit);
        archive = findViewById(R.id.archive);
        deletePermanently = findViewById(R.id.deletePermanently);
        notesEmpty = findViewById(R.id.notesEmpty);

        noteAdapter = new NoteAdapter(this::canEditNote, this::editNote);
        RecyclerView notes = findViewById(R.id.notes);
        notes.setLayoutManager(new LinearLayoutManager(this));
        notes.setAdapter(noteAdapter);

        View addNote = findViewById(R.id.addNote);
        addNote.setVisibility(user.isStaff() ? View.VISIBLE : View.GONE);
        addNote.setOnClickListener(v -> editNote(null));

        edit.setOnClickListener(v -> openEditor());
        archive.setOnClickListener(v -> confirmArchiveToggle());
        deletePermanently.setOnClickListener(v -> confirmPermanentDelete());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (user != null && api().session().hasAccessToken()) loadBooking();
    }

    private void loadBooking() {
        enqueue(
                api().secureApi().booking(bookingId),
                result -> {
                    booking = result;
                    render();
                    loadNotes();
                },
                failure -> errorDialog("Не удалось загрузить бронирование", failure)
        );
    }

    private void render() {
        toolbar.setTitle(booking.ticketNumber);
        statusBadge.setText(booking.archived ? UiText.status(booking.status) + " · в архиве" : UiText.status(booking.status));

        String tags = booking.tags == null || booking.tags.isEmpty() ? "—" : String.join(", ", booking.tags);
        String description = booking.description == null || booking.description.isBlank() ? "—" : booking.description;

        details.setText(getString(
                R.string.booking_details,
                booking.eventTitle,
                booking.customerName,
                UiText.money(booking.price),
                UiText.yesNo(booking.vip),
                UiText.priority(booking.priority),
                tags,
                description,
                UiText.dateTime(booking.createdAt),
                UiText.dateTime(booking.updatedAt)
        ));

        boolean canArchive = user.isStaff() || (user.isBuyer() && booking.status == ApiModels.BookingStatus.NEW);
        boolean canToggleArchive = booking.archived ? user.isStaff() : canArchive;
        boolean isBuyerEditable = booking.status == ApiModels.BookingStatus.NEW
                || booking.status == ApiModels.BookingStatus.CONFIRMED;
        boolean canEdit = user.canEditBookings() && !booking.archived && (!user.isBuyer() || isBuyerEditable);

        edit.setVisibility(canEdit ? View.VISIBLE : View.GONE);
        archive.setVisibility(canToggleArchive ? View.VISIBLE : View.GONE);
        archive.setText(booking.archived ? R.string.restore : R.string.archive);
        deletePermanently.setVisibility(user.isAdmin() && booking.archived ? View.VISIBLE : View.GONE);
    }

    private void openEditor() {
        Intent intent = new Intent(this, BookingEditActivity.class);
        intent.putExtra(BookingEditActivity.EXTRA_BOOKING_ID, bookingId);
        startActivity(intent);
    }

    private void confirmArchiveToggle() {
        boolean isRestore = booking.archived;

        new MaterialAlertDialogBuilder(this)
                .setTitle(isRestore ? "Восстановить бронирование?" : "Убрать бронирование в архив?")
                .setMessage(isRestore
                        ? "Запись вернётся в список активных."
                        : "Запись пропадёт из списка активных. Её можно будет восстановить.")
                .setNegativeButton("Отмена", null)
                .setPositiveButton(isRestore ? R.string.restore : R.string.archive, (dialog, which) -> toggleArchive(isRestore))
                .show();
    }

    private void toggleArchive(boolean isRestore) {
        Call<ApiModels.Booking> call = isRestore
                ? api().secureApi().restoreBooking(bookingId)
                : api().secureApi().archiveBooking(bookingId);

        enqueue(
                call,
                result -> {
                    booking = result;
                    render();
                    message(isRestore ? "Бронирование восстановлено" : "Бронирование в архиве");
                },
                failure -> errorDialog("Действие не выполнено", failure)
        );
    }

    private void confirmPermanentDelete() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Удалить навсегда?")
                .setMessage("Бронирование " + booking.ticketNumber + " и его заметки удалятся без возможности восстановления.")
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Удалить навсегда", (dialog, which) -> enqueue(
                        api().secureApi().deleteBookingPermanently(bookingId),
                        unused -> {
                            message("Бронирование удалено");
                            finish();
                        },
                        failure -> errorDialog("Удаление не выполнено", failure)
                ))
                .show();
    }

    private void loadNotes() {
        enqueue(
                api().secureApi().notes(bookingId),
                this::showNotes,
                failure -> errorDialog("Не удалось загрузить заметки", failure)
        );
    }

    private void showNotes(List<ApiModels.Note> notes) {
        noteAdapter.submit(notes);
        notesEmpty.setVisibility(notes.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private boolean canEditNote(ApiModels.Note note) {
        return user.isAdmin() || (user.isStaff() && user.id.equals(note.authorId));
    }

    private void editNote(@Nullable ApiModels.Note note) {
        View view = getLayoutInflater().inflate(R.layout.dialog_note, null, false);
        EditText body = view.findViewById(R.id.noteBody);
        CheckBox pinned = view.findViewById(R.id.notePinned);
        TextView error = view.findViewById(R.id.noteError);

        if (note != null) {
            body.setText(note.body);
            pinned.setChecked(note.pinned);
        }

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
                .setTitle(note == null ? "Новая заметка" : "Заметка")
                .setView(view)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Сохранить", null);
        if (note != null) builder.setNeutralButton("Удалить", null);

        AlertDialog dialog = builder.create();
        dialog.setOnShowListener(ignored -> {
            Button save = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            save.setOnClickListener(v -> saveNote(dialog, note, text(body).trim(), pinned.isChecked(), error));

            if (note != null) {
                dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> confirmDeleteNote(dialog, note, error));
            }
        });
        dialog.show();
    }

    private void saveNote(AlertDialog dialog, @Nullable ApiModels.Note note, String body, boolean isPinned, TextView error) {
        if (body.isEmpty()) {
            showError(error, "Введите текст заметки");
            return;
        }

        ApiModels.NoteRequest request = new ApiModels.NoteRequest(body, isPinned, note == null ? null : note.version);
        Call<ApiModels.Note> call = note == null
                ? api().secureApi().createNote(bookingId, request)
                : api().secureApi().updateNote(bookingId, note.id, request);

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
        enqueue(
                call,
                saved -> {
                    dialog.dismiss();
                    loadNotes();
                },
                failure -> {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                    showError(error, failure);
                }
        );
    }

    private void confirmDeleteNote(AlertDialog noteDialog, ApiModels.Note note, TextView error) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Удалить заметку?")
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Удалить", (dialog, which) -> enqueue(
                        api().secureApi().deleteNote(bookingId, note.id),
                        unused -> {
                            noteDialog.dismiss();
                            loadNotes();
                        },
                        failure -> showError(error, failure)
                ))
                .show();
    }
}
