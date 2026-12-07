package ru.ticketpoint.android.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.google.android.material.appbar.MaterialToolbar;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import retrofit2.Call;
import ru.ticketpoint.android.R;
import ru.ticketpoint.android.model.ApiModels;
import ru.ticketpoint.android.util.BookingRules;
import ru.ticketpoint.android.util.UiText;

public final class BookingEditActivity extends SecureActivity {
    public static final String EXTRA_BOOKING_ID = "booking_id";

    private EditText ticketNumber;
    private Spinner customer;
    private TextView buyerName;
    private Spinner event;
    private TextView price;
    private Spinner status;
    private CheckBox vip;
    private EditText description;
    private EditText tags;
    private ProgressBar progress;
    private View save;

    private final List<ApiModels.Customer> customers = new ArrayList<>();
    private final List<ApiModels.Event> events = new ArrayList<>();
    private List<ApiModels.BookingStatus> statuses = List.of();
    private ApiModels.User user;
    @Nullable
    private String bookingId;
    @Nullable
    private ApiModels.Booking booking;

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        if (!requireSession()) return;

        user = currentUser();
        if (!user.canEditBookings()) {
            message("Наблюдатель не может изменять бронирования");
            finish();
            return;
        }

        setContentView(R.layout.activity_booking_edit);
        bookingId = getIntent().getStringExtra(EXTRA_BOOKING_ID);
        bindViews();
        loadCustomers();
    }

    private void bindViews() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        toolbar.setTitle(bookingId == null ? R.string.booking_new : R.string.booking_edit);

        ticketNumber = findViewById(R.id.ticketNumber);
        customer = findViewById(R.id.customer);
        buyerName = findViewById(R.id.buyerName);
        event = findViewById(R.id.event);
        price = findViewById(R.id.price);
        status = findViewById(R.id.status);
        vip = findViewById(R.id.vip);
        description = findViewById(R.id.description);
        tags = findViewById(R.id.tags);
        progress = findViewById(R.id.progress);
        save = findViewById(R.id.save);

        boolean isBuyer = user.isBuyer();
        customer.setVisibility(isBuyer ? View.GONE : View.VISIBLE);
        buyerName.setVisibility(isBuyer ? View.VISIBLE : View.GONE);
        findViewById(R.id.staffFields).setVisibility(isBuyer ? View.GONE : View.VISIBLE);

        event.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                price.setText(getString(R.string.booking_price, UiText.money(events.get(position).price)));
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                price.setText("");
            }
        });

        save.setOnClickListener(v -> save());
    }

    private void loadCustomers() {
        setLoading(true);
        enqueue(
                api().secureApi().customers(),
                result -> {
                    customers.clear();
                    customers.addAll(result);
                    loadEvents();
                },
                this::showLoadError
        );
    }

    private void loadEvents() {
        enqueue(
                api().secureApi().events(),
                result -> {
                    events.clear();
                    events.addAll(result);

                    if (bookingId == null) {
                        showForm();
                        return;
                    }

                    loadBooking(bookingId);
                },
                this::showLoadError
        );
    }

    private void loadBooking(String id) {
        enqueue(
                api().secureApi().booking(id),
                result -> {
                    booking = result;
                    showForm();
                },
                this::showLoadError
        );
    }

    private void showLoadError(String failure) {
        setLoading(false);
        errorDialog("Не удалось загрузить данные формы", failure);
    }

    private void showForm() {
        setLoading(false);

        String currentEventId = booking == null ? null : booking.eventId;
        events.removeIf(item -> !item.available && !item.id.equals(currentEventId));

        if (events.isEmpty()) {
            errorDialog("Нет мероприятий", "Сейчас нет активных будущих мероприятий для бронирования.");
            save.setEnabled(false);
            return;
        }

        List<String> eventLabels = new ArrayList<>();
        for (ApiModels.Event item : events) eventLabels.add(UiText.event(item));
        event.setAdapter(spinnerAdapter(eventLabels));

        List<String> customerLabels = new ArrayList<>();
        for (ApiModels.Customer item : customers) customerLabels.add(item.name);
        customer.setAdapter(spinnerAdapter(customerLabels));
        buyerName.setText(getString(R.string.booking_buyer, user.name));

        statuses = BookingRules.selectableStatuses(booking == null ? null : booking.status, user.isBuyer());
        List<String> statusLabels = new ArrayList<>();
        for (ApiModels.BookingStatus item : statuses) statusLabels.add(UiText.status(item));
        status.setAdapter(spinnerAdapter(statusLabels));

        if (booking != null) populate(booking);
    }

    private void populate(ApiModels.Booking value) {
        ticketNumber.setText(value.ticketNumber);
        ticketNumber.setEnabled(false);
        vip.setChecked(value.vip);
        description.setText(value.description);
        tags.setText(value.tags == null ? "" : String.join(", ", value.tags));

        for (int i = 0; i < events.size(); i++) {
            if (events.get(i).id.equals(value.eventId)) event.setSelection(i);
        }

        for (int i = 0; i < customers.size(); i++) {
            if (customers.get(i).id.equals(value.customerId)) customer.setSelection(i);
        }
    }

    private ArrayAdapter<String> spinnerAdapter(List<String> labels) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);

        return adapter;
    }

    private void save() {
        ApiModels.BookingRequest request = buildRequest();
        if (request == null) return;

        Call<ApiModels.Booking> call = bookingId == null
                ? api().secureApi().createBooking(request)
                : api().secureApi().updateBooking(bookingId, request);

        setLoading(true);
        enqueue(
                call,
                saved -> {
                    message(bookingId == null ? "Бронирование создано" : "Изменения сохранены");
                    finish();
                },
                failure -> {
                    setLoading(false);
                    errorDialog("Не удалось сохранить бронирование", failure);
                }
        );
    }

    @Nullable
    private ApiModels.BookingRequest buildRequest() {
        String ticketError = BookingRules.validateTicketNumber(text(ticketNumber));
        if (ticketError != null) {
            ticketNumber.setError(ticketError);
            ticketNumber.requestFocus();
            return null;
        }

        Long customerId = selectedCustomerId();
        if (customerId == null) {
            errorDialog("Не выбран покупатель", "Список покупателей пуст. Обратитесь к администратору.");
            return null;
        }

        Set<String> tagSet;
        try {
            tagSet = BookingRules.parseTags(text(tags));
        } catch (IllegalArgumentException ex) {
            tags.setError(ex.getMessage());
            tags.requestFocus();
            return null;
        }

        ApiModels.BookingRequest request = new ApiModels.BookingRequest();
        request.ticketNumber = nullable(text(ticketNumber));
        request.customerId = customerId;
        request.eventId = events.get(event.getSelectedItemPosition()).id;
        request.status = statuses.get(status.getSelectedItemPosition());
        request.description = nullable(text(description));
        request.version = booking == null ? null : booking.version;

        if (user.isBuyer()) {
            request.vip = booking != null && booking.vip;
            request.tags = booking == null || booking.tags == null ? Set.of() : new LinkedHashSet<>(booking.tags);
        } else {
            request.vip = vip.isChecked();
            request.tags = tagSet;
        }

        return request;
    }

    @Nullable
    private Long selectedCustomerId() {
        if (user.isBuyer() && booking != null) return booking.customerId;
        if (customers.isEmpty()) return null;

        int position = user.isBuyer() ? 0 : customer.getSelectedItemPosition();

        return customers.get(position).id;
    }

    private void setLoading(boolean isLoading) {
        progress.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        save.setEnabled(!isLoading);
    }
}
