package edu.uol.internshiptracker;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class AddEditActivity extends AppCompatActivity {

    public static final String EXTRA_APP_ID = "APP_ID";
    private static final String[] STATUS_OPTIONS = {"Applied", "Interview", "Offer", "Rejected"};

    private EditText etCompany;
    private EditText etRole;
    private EditText etNotes;
    private Spinner spinnerStatus;
    private TextView tvAppliedOn;
    private MaterialButton btnPickDate;
    private MaterialButton btnSave;
    private MaterialToolbar toolbar;

    private DatabaseReference applicationsRef;
    private String editAppId;
    private final Calendar selectedDate = Calendar.getInstance();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            finish();
            return;
        }

        applicationsRef = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(user.getUid())
                .child("applications");

        toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        etCompany = findViewById(R.id.etCompany);
        etRole = findViewById(R.id.etRole);
        etNotes = findViewById(R.id.etNotes);
        spinnerStatus = findViewById(R.id.spinnerStatus);
        tvAppliedOn = findViewById(R.id.tvAppliedOn);
        btnPickDate = findViewById(R.id.btnPickDate);
        btnSave = findViewById(R.id.btnSave);

        ArrayAdapter<String> statusAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                STATUS_OPTIONS
        );
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerStatus.setAdapter(statusAdapter);

        tvAppliedOn.setText(dateFormat.format(selectedDate.getTime()));
        btnPickDate.setOnClickListener(v -> showDatePicker());
        tvAppliedOn.setOnClickListener(v -> showDatePicker());

        editAppId = getIntent().getStringExtra(EXTRA_APP_ID);
        if (editAppId != null && !editAppId.isEmpty()) {
            toolbar.setTitle(R.string.edit_application);
            loadExistingApplication(editAppId);
        } else {
            toolbar.setTitle(R.string.add_application);
        }

        btnSave.setOnClickListener(v -> saveApplication());
    }

    private void showDatePicker() {
        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    selectedDate.set(year, month, dayOfMonth);
                    tvAppliedOn.setText(dateFormat.format(selectedDate.getTime()));
                },
                selectedDate.get(Calendar.YEAR),
                selectedDate.get(Calendar.MONTH),
                selectedDate.get(Calendar.DAY_OF_MONTH)
        );
        dialog.show();
    }

    private void loadExistingApplication(String appId) {
        applicationsRef.child(appId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                InternshipApplication app = snapshot.getValue(InternshipApplication.class);
                if (app == null) {
                    Toast.makeText(AddEditActivity.this, "Application not found", Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                etCompany.setText(app.getCompany());
                etRole.setText(app.getRole());
                etNotes.setText(app.getNotes());
                if (app.getAppliedOn() != null && !app.getAppliedOn().isEmpty()) {
                    tvAppliedOn.setText(app.getAppliedOn());
                }
                if (app.getStatus() != null) {
                    for (int i = 0; i < STATUS_OPTIONS.length; i++) {
                        if (STATUS_OPTIONS[i].equalsIgnoreCase(app.getStatus())) {
                            spinnerStatus.setSelection(i);
                            break;
                        }
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(AddEditActivity.this, "Failed to load: " + error.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void saveApplication() {
        String company = etCompany.getText().toString().trim();
        String role = etRole.getText().toString().trim();
        String status = spinnerStatus.getSelectedItem().toString();
        String appliedOn = tvAppliedOn.getText().toString().trim();
        String notes = etNotes.getText().toString().trim();

        if (TextUtils.isEmpty(company)) {
            etCompany.setError("Company is required");
            etCompany.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(role)) {
            etRole.setError("Role is required");
            etRole.requestFocus();
            return;
        }

        btnSave.setEnabled(false);

        if (editAppId == null || editAppId.isEmpty()) {
            // Create new record
            String id = applicationsRef.push().getKey();
            if (id == null) {
                btnSave.setEnabled(true);
                Toast.makeText(this, "Could not generate application key", Toast.LENGTH_SHORT).show();
                return;
            }
            InternshipApplication app = new InternshipApplication(id, company, role, status, appliedOn, notes);
            applicationsRef.child(id).setValue(app)
                    .addOnSuccessListener(unused -> {
                        Toast.makeText(this, "Application saved", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        btnSave.setEnabled(true);
                        Toast.makeText(this, "Save failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    });
        } else {
            // Update existing record in place using updateChildren
            Map<String, Object> updates = new HashMap<>();
            updates.put("company", company);
            updates.put("role", role);
            updates.put("status", status);
            updates.put("appliedOn", appliedOn);
            updates.put("notes", notes);

            applicationsRef.child(editAppId).updateChildren(updates)
                    .addOnSuccessListener(unused -> {
                        Toast.makeText(this, "Application updated", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        btnSave.setEnabled(true);
                        Toast.makeText(this, "Update failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    });
        }
    }
}
