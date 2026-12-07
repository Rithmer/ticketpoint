package ru.ticketpoint.android.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.appbar.MaterialToolbar;

import java.util.ArrayList;
import java.util.List;

import ru.ticketpoint.android.R;
import ru.ticketpoint.android.model.ApiModels;
import ru.ticketpoint.android.ui.adapter.SimpleListAdapter;
import ru.ticketpoint.android.util.UiText;

public final class AuditActivity extends SecureActivity {
    private static final int PAGE_SIZE = 30;

    private SimpleListAdapter<ApiModels.Audit> adapter;
    private EditText search;
    private SwipeRefreshLayout swipe;
    private TextView emptyView;
    private TextView pageInfo;
    private View previous;
    private View next;
    private String query;
    private int page;
    private int totalPages;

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
        toolbar.setTitle(R.string.audit);
        toolbar.setNavigationOnClickListener(v -> finish());

        search = findViewById(R.id.search);
        search.setHint(R.string.audit_search_hint);
        swipe = findViewById(R.id.swipe);
        emptyView = findViewById(R.id.empty);
        pageInfo = findViewById(R.id.pageInfo);
        previous = findViewById(R.id.previous);
        next = findViewById(R.id.next);

        findViewById(R.id.add).setVisibility(View.GONE);
        findViewById(R.id.pagination).setVisibility(View.VISIBLE);
        findViewById(R.id.searchButton).setOnClickListener(v -> {
            query = nullable(text(search));
            goToPage(0);
        });
        swipe.setOnRefreshListener(this::load);
        previous.setOnClickListener(v -> goToPage(page - 1));
        next.setOnClickListener(v -> goToPage(page + 1));

        adapter = new SimpleListAdapter<>(null);
        RecyclerView list = findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        load();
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
                api().secureApi().audit(query, page, PAGE_SIZE, "occurredAt", "desc"),
                this::showPage,
                failure -> {
                    swipe.setRefreshing(false);
                    errorDialog("Не удалось загрузить журнал аудита", failure);
                }
        );
    }

    private void showPage(ApiModels.PageResponse<ApiModels.Audit> result) {
        swipe.setRefreshing(false);

        List<SimpleListAdapter.Item<ApiModels.Audit>> rows = new ArrayList<>();
        for (ApiModels.Audit item : result.content) {
            rows.add(new SimpleListAdapter.Item<>(UiText.auditEvent(item.eventType), subtitle(item), item));
        }

        page = result.number;
        totalPages = result.totalPages;
        adapter.submit(rows);

        emptyView.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
        pageInfo.setText(getString(R.string.page_info, page + 1, Math.max(1, totalPages), result.totalElements));
        previous.setEnabled(!result.first);
        next.setEnabled(!result.last);
    }

    private static String subtitle(ApiModels.Audit item) {
        String actor = item.actor == null ? "система" : item.actor;

        String correlation = item.correlationId == null ? "" : "\nКод запроса: " + item.correlationId;

        return actor + " · " + UiText.dateTime(item.occurredAt) + "\n" + item.summary + correlation;
    }
}
