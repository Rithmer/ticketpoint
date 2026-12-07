package ru.ticketpoint.android.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import ru.ticketpoint.android.R;

public final class SimpleListAdapter<T> extends RecyclerView.Adapter<SimpleListAdapter.Holder> {
    public record Item<T>(String title, String subtitle, T value) {
    }

    private final List<Item<T>> items = new ArrayList<>();
    @Nullable
    private final Consumer<T> onClick;

    public SimpleListAdapter(@Nullable Consumer<T> onClick) {
        this.onClick = onClick;
    }

    public void submit(List<Item<T>> values) {
        items.clear();
        items.addAll(values);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_simple, parent, false);

        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Item<T> item = items.get(position);

        holder.title.setText(item.title());
        holder.subtitle.setText(item.subtitle());
        holder.itemView.setOnClickListener(onClick == null ? null : v -> onClick.accept(item.value()));
        holder.itemView.setClickable(onClick != null);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView subtitle;

        Holder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.title);
            subtitle = itemView.findViewById(R.id.subtitle);
        }
    }
}
