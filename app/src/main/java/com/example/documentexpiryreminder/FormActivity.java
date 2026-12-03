package com.example.documentexpiryreminder;

import android.app.DatePickerDialog;
import android.content.ContentValues;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.IOException;
import java.time.LocalDate;

public class FormActivity extends AppCompatActivity {

    public static final String EXTRA_ID = "id";

    private DbHelper db;
    private long editId = -1;
    private LocalDate issueDate = LocalDate.now();
    private LocalDate expiryDate = LocalDate.now();
    private Uri cameraUri;

    private EditText editName;
    private Spinner spinnerCategory;
    private Button buttonIssue;
    private Button buttonExpiry;
    private Button buttonScan;

    private final TextRecognizer recognizer =
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);

    private final ActivityResultLauncher<String> pickImage = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    scan(uri);
                }
            });

    private final ActivityResultLauncher<Uri> takePicture = registerForActivityResult(
            new ActivityResultContracts.TakePicture(), success -> {
                if (success && cameraUri != null) {
                    scan(cameraUri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_form);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        db = new DbHelper(this);

        TextView textTitle = findViewById(R.id.textTitle);
        editName = findViewById(R.id.editName);
        spinnerCategory = findViewById(R.id.spinnerCategory);
        buttonIssue = findViewById(R.id.buttonIssue);
        buttonExpiry = findViewById(R.id.buttonExpiry);
        buttonScan = findViewById(R.id.buttonScan);
        Button buttonSave = findViewById(R.id.buttonSave);
        Button buttonDelete = findViewById(R.id.buttonDelete);

        spinnerCategory.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, Utils.CATEGORIES));

        editId = getIntent().getLongExtra(EXTRA_ID, -1);
        if (editId != -1) {
            Document doc = db.getDocument(editId);
            if (doc != null) {
                textTitle.setText("Edit Document");
                editName.setText(doc.getName());
                spinnerCategory.setSelection(Utils.CATEGORIES.indexOf(doc.getCategory()));
                issueDate = LocalDate.parse(doc.getIssueDate());
                expiryDate = LocalDate.parse(doc.getExpiryDate());
                buttonDelete.setVisibility(View.VISIBLE);
            } else {
                editId = -1;
            }
        }

        showDates();

        buttonIssue.setOnClickListener(view -> pickDate(true));
        buttonExpiry.setOnClickListener(view -> pickDate(false));
        buttonScan.setOnClickListener(view -> startScan());
        buttonSave.setOnClickListener(view -> save());
        buttonDelete.setOnClickListener(view -> confirmDelete());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        recognizer.close();
    }

    private void showDates() {
        buttonIssue.setText(issueDate.toString());
        buttonExpiry.setText(expiryDate.toString());
    }

    private void pickDate(boolean issue) {
        LocalDate current = issue ? issueDate : expiryDate;
        new DatePickerDialog(this, (picker, year, month, day) -> {
            LocalDate chosen = LocalDate.of(year, month + 1, day);
            if (issue) {
                issueDate = chosen;
            } else {
                expiryDate = chosen;
            }
            showDates();
        }, current.getYear(), current.getMonthValue() - 1, current.getDayOfMonth()).show();
    }

    private void startScan() {
        new AlertDialog.Builder(this)
                .setTitle("Scan document")
                .setItems(new String[]{"Camera", "Gallery"}, (dialog, which) -> {
                    if (which == 0) {
                        openCamera();
                    } else {
                        pickImage.launch("image/*");
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void openCamera() {
        try {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, "scan_" + System.currentTimeMillis() + ".jpg");
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            cameraUri = getContentResolver().insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (cameraUri != null) {
                takePicture.launch(cameraUri);
            }
        } catch (Exception e) {
            Toast.makeText(this, "Camera is not available. Please use Gallery.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void setScanning(boolean scanning) {
        buttonScan.setEnabled(!scanning);
        buttonScan.setText(scanning
                ? "Reading document..."
                : "Scan document (fill the dates from a photo)");
    }

    private void scan(Uri uri) {
        setScanning(true);
        try {
            InputImage image = InputImage.fromFilePath(this, uri);
            recognizer.process(image)
                    .addOnSuccessListener(result -> {
                        setScanning(false);
                        handleText(result.getText());
                    })
                    .addOnFailureListener(e -> {
                        setScanning(false);
                        showScanError();
                    });
        } catch (IOException e) {
            setScanning(false);
            showScanError();
        }
    }

    private void showScanError() {
        new AlertDialog.Builder(this)
                .setTitle("Scan failed")
                .setMessage("Could not read the document. Try a clearer photo or enter the dates manually.")
                .setPositiveButton("OK", null)
                .show();
    }

    private void handleText(String text) {
        LocalDate[] dates = DateParser.extractDates(text);
        LocalDate foundIssue = dates[0];
        LocalDate foundExpiry = dates[1];

        if (foundIssue == null && foundExpiry == null) {
            new AlertDialog.Builder(this)
                    .setTitle("No dates found")
                    .setMessage("Could not find any dates in the photo. Try a clearer photo or enter the dates manually.")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }

        if (foundIssue != null) {
            issueDate = foundIssue;
        }
        if (foundExpiry != null) {
            expiryDate = foundExpiry;
            if (foundIssue == null && expiryDate.isBefore(issueDate)) {
                issueDate = expiryDate;
            }
        }
        showDates();

        new AlertDialog.Builder(this)
                .setTitle("Scan result")
                .setMessage("Issue date: " + (foundIssue != null ? foundIssue : "not found")
                        + "\nExpiry date: " + (foundExpiry != null ? foundExpiry : "not found")
                        + "\n\nPlease check the dates before saving.")
                .setPositiveButton("OK", null)
                .show();
    }

    private void save() {
        String name = editName.getText().toString().trim();
        if (name.isEmpty()) {
            Toast.makeText(this, "Please enter the document name.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (expiryDate.isBefore(issueDate)) {
            Toast.makeText(this, "Expiry date cannot be before the issue date.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String category = (String) spinnerCategory.getSelectedItem();
        long id = editId;
        if (id == -1) {
            id = db.addDocument(new Document(0, name, category,
                    issueDate.toString(), expiryDate.toString()));
        } else {
            db.updateDocument(new Document(id, name, category,
                    issueDate.toString(), expiryDate.toString()));
        }

        Document saved = db.getDocument(id);
        if (saved != null) {
            ReminderScheduler.schedule(this, saved);
        }
        finish();
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("Delete document")
                .setMessage("Are you sure you want to delete this document?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {
                    ReminderScheduler.cancel(this, editId);
                    db.deleteDocument(editId);
                    finish();
                })
                .show();
    }
}