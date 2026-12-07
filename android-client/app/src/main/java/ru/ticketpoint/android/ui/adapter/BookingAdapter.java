package ru.ticketpoint.android.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

import ru.ticketpoint.android.R;
import ru.ticketpoint.android.model.ApiModels;
import ru.ticketpoint.android.util.UiText;

public final class BookingAdapter extends RecyclerView.Adapter<BookingAdapter.Holder> {
    private final List<ApiModels.Booking> items = new ArrayList<>();
    private final Set<String> selectedIds = new LinkedHashSet<>();
    private final boolean isSelectionEnabled;
    private final Consumer<ApiModels.Booking> onOpen;
    private final Consumer<Integer> onSelectionChanged;

    public BookingAdapter(boolean isSelectionEnabled,
                          Consumer<ApiModels.Booking> onOpen,
                          Consumer<Integer> onSelectionChanged) {
        this.isSelectionEnabled = isSelectionEnabled;
        this.onOpen = onOpen;
        this.onSelectionChanged = onSelectionChanged;
    }

    public void submit(List<ApiModels.Booking> values) {
        items.clear();
        items.addAll(values);

        Set<String> visibleIds = new HashSet<>();
        for (ApiModels.Booking booking : items) visibleIds.add(booking.id);
        selectedIds.retainAll(visibleIds);

        notifyDataSetChanged();
        onSelectionChanged.accept(selectedIds.size());
    }

    public Set<String> selectedIds() {
        return Set.copyOf(selectedIds);
    }

    public void clearSelection() {
        selectedIds.clear();
        notifyDataSetChanged();
        onSelectionChanged.accept(0);
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_booking, parent, false);

        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        ApiModels.Booking booking = items.get(position);

        holder.title.setText(booking.eventTitle);
        holder.ticket.setText(holder.itemView.getContext().getString(
                R.string.booking_ticket_line, booking.ticketNumber, booking.customerName));
        holder.status.setText(UiText.status(booking.status));
        holder.meta.setText(meta(booking));

        holder.selected.setVisibility(isSelectionEnabled ? View.VISIBLE : View.GONE);
        holder.selected.setOnCheckedChangeListener(null);
        holder.selected.setChecked(selectedIds.contains(booking.id));
        holder.selected.setOnCheckedChangeListener((button, isChecked) -> toggle(booking.id, isChecked));

        holder.itemView.setOnClickListener(v -> onOpen.accept(booking));
        holder.itemView.setOnLongClickListener(v -> {
            if (!isSelectionEnabled) return false;

            holder.selected.toggle();

            return true;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private void toggle(String id, boolean isChecked) {
        if (isChecked) selectedIds.add(id); else selectedIds.remove(id);

        onSelectionChanged.accept(selectedIds.size());
    }

    private static String meta(ApiModels.Booking booking) {
        StringBuilder text = new StringBuilder(UiText.money(booking.price))
                .append(" · приоритет ")
                .append(UiText.priority(booking.priority).toLowerCase(Locale.ROOT));

        if (booking.vip) text.append(" · VIP");
        if (booking.archived) text.append(" · в архиве");
        if (booking.tags != null && !booking.tags.isEmpty()) text.append(" · #").append(String.join(" #", booking.tags));

        return text.toString();
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final CheckBox selected;
        final TextView title;
        final TextView ticket;
        final TextView status;
        final TextView meta;

        Holder(@NonNull View itemView) {
            super(itemView);
            selected = itemView.findViewById(R.id.selected);
            title = itemView.findViewById(R.id.title);
            ticket = itemView.findViewById(R.id.ticket);
            status = itemView.findViewById(R.id.status);
            meta = itemView.findViewById(R.id.meta);
        }
    }
}
