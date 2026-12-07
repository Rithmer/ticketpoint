package ru.ticketpoint.android.ui;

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
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import ru.ticketpoint.android.R;
import ru.ticketpoint.android.model.ApiModels;
import ru.ticketpoint.android.ui.adapter.SimpleListAdapter;
import ru.ticketpoint.android.util.UiText;

public final class EventsActivity extends SecureActivity {
    private static final BigDecimal MAX_PRICE = new BigDecimal("9999999999.99");

    private final List<ApiModels.Event> events = new ArrayList<>();
    private SimpleListAdapter<ApiModels.Event> adapter;
    private EditText search;
    private SwipeRefreshLayout swipe;
    private TextView emptyView;
    private boolean isAdmin;

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        if (!requireSession()) return;

        setContentView(R.layout.activity_simple_list);
        isAdmin = currentUser().isAdmin();

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(R.string.events);
        toolbar.setNavigationOnClickListener(v -> finish());

        search = findViewById(R.id.search);
        search.setHint(R.string.events_search_hint);
        swipe = findViewById(R.id.swipe);
        emptyView = findViewById(R.id.empty);
        findViewById(R.id.searchButton).setOnClickListener(v -> render());
        swipe.setOnRefreshListener(this::load);

        adapter = new SimpleListAdapter<>(isAdmin ? this::editEvent : null);
        RecyclerView list = findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        View add = findViewById(R.id.add);
        add.setContentDescription(getString(R.string.event_new));
        add.setVisibility(isAdmin ? View.VISIBLE : View.GONE);
        add.setOnClickListener(v -> editEvent(null));

        load();
    }

    private void load() {
        swipe.setRefreshing(true);
        enqueue(
                api().secureApi().events(),
                result -> {
                    swipe.setRefreshing(false);
                    events.clear();
                    events.addAll(result);
                    render();
                },
                failure -> {
                    swipe.setRefreshing(false);
                    errorDialog("Не удалось загрузить мероприятия", failure);
                }
        );
    }

    private void render() {
        String query = text(search).trim().toLowerCase(Locale.ROOT);
        List<SimpleListAdapter.Item<ApiModels.Event>> rows = new ArrayList<>();

        for (ApiModels.Event item : events) {
            boolean matches = item.title.toLowerCase(Locale.ROOT).contains(query)
                    || item.venue.toLowerCase(Locale.ROOT).contains(query);
            if (!matches) continue;

            rows.add(new SimpleListAdapter.Item<>(item.title, subtitle(item), item));
        }

        adapter.submit(rows);
        emptyView.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private static String subtitle(ApiModels.Event item) {
        return item.venue + " · " + UiText.dateTime(item.startsAt) + "\n" + UiText.money(item.price) + " · " + state(item);
    }

    private static String state(ApiModels.Event item) {
        if (!item.active) return "отключено";
        if (!item.available) return "уже прошло";

        return "открыто для бронирования";
    }

    private void editEvent(@Nullable ApiModels.Event existing) {
        View view = getLayoutInflater().inflate(R.layout.dialog_event, null, false);
        EditText title = view.findViewById(R.id.eventTitle);
        EditText venue = view.findViewById(R.id.eventVenue);
        EditText startsAt = view.findViewById(R.id.eventStartsAt);
        EditText price = view.findViewById(R.id.eventPrice);
        CheckBox active = view.findViewById(R.id.eventActive);
        TextView error = view.findViewById(R.id.eventError);

        active.setChecked(existing == null || existing.active);

        if (existing != null) {
            title.setText(existing.title);
            venue.setText(existing.venue);
            startsAt.setText(UiText.dateTime(existing.startsAt));
            price.setText(existing.price.toPlainString());
        }

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
                .setTitle(existing == null ? R.string.event_new : R.string.event_edit)
                .setView(view)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Сохранить", null);
        if (existing != null) builder.setNeutralButton(existing.active ? "Отключить" : "Включить", null);

        AlertDialog dialog = builder.create();
        dialog.setOnShowListener(ignored -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                ApiModels.EventRequest request = buildRequest(title, venue, startsAt, price, active.isChecked(), error);
                if (request == null) return;

                request.version = existing == null ? null : existing.version;
                send(dialog, existing, request, error);
            });

            if (existing != null) {
                dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> toggleActive(dialog, existing, error));
            }
        });
        dialog.show();
    }

    private void toggleActive(AlertDialog dialog, ApiModels.Event existing, TextView error) {
        ApiModels.EventRequest request = new ApiModels.EventRequest();
        request.title = existing.title;
        request.venue = existing.venue;
        request.startsAt = existing.startsAt;
        request.price = existing.price;
        request.active = !existing.active;
        request.version = existing.version;

        send(dialog, existing, request, error);
    }

    private void send(AlertDialog dialog, @Nullable ApiModels.Event existing, ApiModels.EventRequest request, TextView error) {
        Call<ApiModels.Event> call = existing == null
                ? api().secureApi().createEvent(request)
                : api().secureApi().updateEvent(existing.id, request);
        Button save = dialog.getButton(AlertDialog.BUTTON_POSITIVE);

        save.setEnabled(false);
        enqueue(
                call,
                saved -> {
                    dialog.dismiss();
                    load();
                },
                failure -> {
                    save.setEnabled(true);
                    showError(error, failure);
                }
        );
    }

    @Nullable
    private static ApiModels.EventRequest buildRequest(EditText title,
                                                      EditText venue,
                                                      EditText startsAt,
                                                      EditText price,
                                                      boolean isActive,
                                                      TextView error) {
        String titleValue = text(title).trim();
        String venueValue = text(venue).trim();

        if (titleValue.isEmpty() || venueValue.isEmpty()) {
            showError(error, "Укажите название и площадку");
            return null;
        }

        ApiModels.EventRequest request = new ApiModels.EventRequest();
        request.title = titleValue;
        request.venue = venueValue;
        request.active = isActive;

        try {
            request.startsAt = UiText.parseDateTime(text(startsAt));
            request.price = parsePrice(text(price));
        } catch (IllegalArgumentException ex) {
            showError(error, ex.getMessage());
            return null;
        }

        return request;
    }

    private static BigDecimal parsePrice(String raw) {
        BigDecimal value;
        try {
            value = new BigDecimal(raw.trim().replace(',', '.'));
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Цена должна быть числом, например 2500 или 1999,90", ex);
        }

        boolean isInRange = value.signum() >= 0 && value.compareTo(MAX_PRICE) <= 0 && value.scale() <= 2;
        if (!isInRange) throw new IllegalArgumentException("Цена: от 0 до 9 999 999 999,99, не больше двух знаков копеек");

        return value;
    }
}
