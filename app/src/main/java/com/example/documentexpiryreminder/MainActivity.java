package com.example.documentexpiryreminder;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private DbHelper db;
    private DocumentAdapter adapter;
    private List<Document> allDocs = new ArrayList<>();
    private Status filter = null;

    private RecyclerView recycler;
    private TextView textCount;
    private TextView textEmpty;
    private TextView numValid;
    private TextView numExpiring;
    private TextView numExpired;
    private MaterialCardView cardValid;
    private MaterialCardView cardExpiring;
    private MaterialCardView cardExpired;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        View header = findViewById(R.id.header);
        int headerTop = header.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            header.setPadding(header.getPaddingLeft(), headerTop + bars.top,
                    header.getPaddingRight(), header.getPaddingBottom());
            view.setPadding(bars.left, 0, bars.right, bars.bottom);
            return insets;
        });

        db = new DbHelper(this);
        ReminderScheduler.createChannel(this);
        askNotificationPermission();

        recycler = findViewById(R.id.recyclerDocuments);
        textCount = findViewById(R.id.textCount);
        textEmpty = findViewById(R.id.textEmpty);
        numValid = findViewById(R.id.numValid);
        numExpiring = findViewById(R.id.numExpiring);
        numExpired = findViewById(R.id.numExpired);
        cardValid = findViewById(R.id.cardValid);
        cardExpiring = findViewById(R.id.cardExpiring);
        cardExpired = findViewById(R.id.cardExpired);
        Button buttonAdd = findViewById(R.id.buttonAdd);
        Button buttonSettings = findViewById(R.id.buttonSettings);

        adapter = new DocumentAdapter(doc -> {
            Intent intent = new Intent(this, FormActivity.class);
            intent.putExtra(FormActivity.EXTRA_ID, doc.getId());
            startActivity(intent);
        });
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);

        buttonAdd.setOnClickListener(view -> startActivity(new Intent(this, FormActivity.class)));
        buttonSettings.setOnClickListener(view ->
                startActivity(new Intent(this, SettingsActivity.class)));

        cardValid.setOnClickListener(view -> toggleFilter(Status.VALID));
        cardExpiring.setOnClickListener(view -> toggleFilter(Status.EXPIRING));
        cardExpired.setOnClickListener(view -> toggleFilter(Status.EXPIRED));
    }

    @Override
    protected void onResume() {
        super.onResume();
        ReminderScheduler.rescheduleAll(this);
        loadDocuments();
    }

    private void askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 100);
        }
    }

    private void toggleFilter(Status status) {
        filter = (filter == status) ? null : status;
        applyFilter();
    }

    private void loadDocuments() {
        allDocs = db.getAllDocuments();
        int valid = 0;
        int expiring = 0;
        int expired = 0;
        for (Document doc : allDocs) {
            switch (Utils.statusOf(doc.getExpiryDate())) {
                case VALID:
                    valid++;
                    break;
                case EXPIRING:
                    expiring++;
                    break;
                default:
                    expired++;
                    break;
            }
        }
        numValid.setText(String.valueOf(valid));
        numExpiring.setText(String.valueOf(expiring));
        numExpired.setText(String.valueOf(expired));
        textCount.setText(allDocs.size() + (allDocs.size() == 1 ? " document" : " documents")
                + " tracked");
        applyFilter();
    }

    private void applyFilter() {
        List<Document> shown = new ArrayList<>();
        for (Document doc : allDocs) {
            if (filter == null || Utils.statusOf(doc.getExpiryDate()) == filter) {
                shown.add(doc);
            }
        }
        adapter.setItems(shown);

        boolean empty = shown.isEmpty();
        textEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        recycler.setVisibility(empty ? View.GONE : View.VISIBLE);
        if (filter == null) {
            textEmpty.setText("No documents yet.\nTap \"+ Add Document\" to add your first one.");
        } else {
            textEmpty.setText("No " + filter.getLabel().toLowerCase() + " documents.\n"
                    + "Tap the tile again to see all documents.");
        }

        highlight(cardValid, Status.VALID, "#2E9E5B");
        highlight(cardExpiring, Status.EXPIRING, "#E69A1C");
        highlight(cardExpired, Status.EXPIRED, "#D64545");
    }

    private void highlight(MaterialCardView card, Status status, String color) {
        int stroke = (int) (3 * getResources().getDisplayMetrics().density);
        card.setStrokeColor(Color.parseColor(color));
        card.setStrokeWidth(filter == status ? stroke : 0);
    }
}