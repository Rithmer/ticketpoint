package ru.ticketpoint.android.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.appbar.MaterialToolbar;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

import ru.ticketpoint.android.R;
import ru.ticketpoint.android.model.ApiModels;
import ru.ticketpoint.android.util.UiText;

public final class DashboardActivity extends SecureActivity {
    private SwipeRefreshLayout swipe;
    private LinearLayout content;

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        if (!requireSession()) return;

        setContentView(R.layout.activity_dashboard);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        swipe = findViewById(R.id.swipe);
        content = findViewById(R.id.content);
        swipe.setOnRefreshListener(this::load);

        load();
    }

    private void load() {
        swipe.setRefreshing(true);
        enqueue(
                api().secureApi().analytics(),
                data -> {
                    swipe.setRefreshing(false);
                    render(data);
                },
                failure -> {
                    swipe.setRefreshing(false);
                    errorDialog("Не удалось загрузить аналитику", failure);
                }
        );
    }

    private void render(ApiModels.Analytics data) {
        content.removeAllViews();

        addStat("Всего бронирований", String.valueOf(data.total));
        addStat("Активных", String.valueOf(data.active));
        addStat("В архиве", String.valueOf(data.archived));
        addStat("VIP-обслуживание", String.valueOf(data.vip));
        addStat("Средняя цена билета", UiText.money(data.averagePrice));

        addGroup("По мероприятиям", data.byEvent, UiText::eventGroup, data.total);
        addGroup("По статусам", data.byStatus, UiText::statusCode, data.total);
        addGroup("По приоритету", data.byPriority, UiText::priorityCode, data.total);
    }

    private void addStat(String label, String value) {
        View row = LayoutInflater.from(this).inflate(R.layout.item_stat, content, false);
        ((TextView) row.findViewById(R.id.label)).setText(label);
        ((TextView) row.findViewById(R.id.value)).setText(value);

        content.addView(row);
    }

    private void addGroup(String title, @Nullable Map<String, Long> counts, UnaryOperator<String> label, long total) {
        TextView header = (TextView) LayoutInflater.from(this).inflate(R.layout.item_section_title, content, false);
        header.setText(title);
        content.addView(header);

        if (counts == null || counts.isEmpty()) {
            addStat("Нет данных", "");
            return;
        }

        List<Map.Entry<String, Long>> sorted = new ArrayList<>(counts.entrySet());
        sorted.sort(Map.Entry.<String, Long>comparingByValue().reversed());

        for (Map.Entry<String, Long> entry : sorted) {
            addGroupRow(label.apply(entry.getKey()), entry.getValue(), total);
        }
    }

    private void addGroupRow(String label, long count, long total) {
        View row = LayoutInflater.from(this).inflate(R.layout.item_group_count, content, false);
        ((TextView) row.findViewById(R.id.label)).setText(label);
        ((TextView) row.findViewById(R.id.value)).setText(String.valueOf(count));

        ProgressBar share = row.findViewById(R.id.share);
        share.setMax(100);
        share.setProgress(total == 0 ? 0 : (int) Math.round(count * 100.0 / total));

        content.addView(row);
    }
}
