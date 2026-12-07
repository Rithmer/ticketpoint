package ru.ticketpoint.android.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

import ru.ticketpoint.android.R;
import ru.ticketpoint.android.model.ApiModels;
import ru.ticketpoint.android.util.UiText;

public final class NoteAdapter extends RecyclerView.Adapter<NoteAdapter.Holder> {
    private final List<ApiModels.Note> items = new ArrayList<>();
    private final Predicate<ApiModels.Note> canEdit;
    private final Consumer<ApiModels.Note> onEdit;

    public NoteAdapter(Predicate<ApiModels.Note> canEdit, Consumer<ApiModels.Note> onEdit) {
        this.canEdit = canEdit;
        this.onEdit = onEdit;
    }

    public void submit(List<ApiModels.Note> values) {
        items.clear();
        items.addAll(values);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_note, parent, false);

        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        ApiModels.Note note = items.get(position);
        boolean isEditable = canEdit.test(note);
        boolean isEdited = note.updatedAt != null && !note.updatedAt.equals(note.createdAt);
        String meta = note.authorName + " · " + UiText.dateTime(note.createdAt) + (isEdited ? " · изменено" : "");

        holder.pinned.setVisibility(note.pinned ? View.VISIBLE : View.GONE);
        holder.meta.setText(meta);
        holder.body.setText(note.body);
        holder.itemView.setOnClickListener(isEditable ? v -> onEdit.accept(note) : null);
        holder.itemView.setClickable(isEditable);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView pinned;
        final TextView meta;
        final TextView body;

        Holder(@NonNull View itemView) {
            super(itemView);
            pinned = itemView.findViewById(R.id.pinned);
            meta = itemView.findViewById(R.id.meta);
            body = itemView.findViewById(R.id.body);
        }
    }
}
