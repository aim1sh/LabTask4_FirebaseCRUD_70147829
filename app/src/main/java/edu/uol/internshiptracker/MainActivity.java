package edu.uol.internshiptracker;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MainActivity extends AppCompatActivity implements ApplicationAdapter.OnApplicationActionListener {

    private View coordinatorRoot;
    private RecyclerView recyclerApplications;
    private TextView tvEmpty;
    private ApplicationAdapter adapter;
    private final List<InternshipApplication> applications = new ArrayList<>();

    private FirebaseAuth mAuth;
    private DatabaseReference applicationsRef;
    private ValueEventListener valueEventListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            goToLogin();
            return;
        }

        setContentView(R.layout.activity_main);

        coordinatorRoot = findViewById(R.id.coordinatorRoot);
        recyclerApplications = findViewById(R.id.recyclerApplications);
        tvEmpty = findViewById(R.id.tvEmpty);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_logout) {
                mAuth.signOut();
                goToLogin();
                return true;
            }
            return false;
        });

        ExtendedFloatingActionButton fabAdd = findViewById(R.id.fabAddApplication);
        fabAdd.setOnClickListener(v -> startActivity(new Intent(this, AddEditActivity.class)));

        adapter = new ApplicationAdapter(applications, this);
        recyclerApplications.setLayoutManager(new LinearLayoutManager(this));
        recyclerApplications.setAdapter(adapter);

        applicationsRef = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(currentUser.getUid())
                .child("applications");

        attachApplicationsListener();
    }

    private void attachApplicationsListener() {
        valueEventListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                applications.clear();
                for (DataSnapshot child : snapshot.getChildren()) {
                    InternshipApplication app = child.getValue(InternshipApplication.class);
                    if (app != null) {
                        if (app.getId() == null) {
                            app.setId(child.getKey());
                        }
                        applications.add(app);
                    }
                }
                Collections.reverse(applications);
                adapter.notifyDataSetChanged();
                tvEmpty.setVisibility(applications.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(MainActivity.this, "Database error: " + error.getMessage(), Toast.LENGTH_LONG).show();
            }
        };
        applicationsRef.addValueEventListener(valueEventListener);
    }

    @Override
    public void onApplicationClick(InternshipApplication application) {
        Intent intent = new Intent(this, AddEditActivity.class);
        intent.putExtra(AddEditActivity.EXTRA_APP_ID, application.getId());
        startActivity(intent);
    }

    @Override
    public void onApplicationLongClick(InternshipApplication application) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Application")
                .setMessage("Delete the application to " + application.getCompany() + "?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> deleteApplication(application))
                .show();
    }

    private void deleteApplication(InternshipApplication application) {
        String id = application.getId();
        if (id == null) {
            return;
        }
        applicationsRef.child(id).removeValue()
                .addOnSuccessListener(unused -> Snackbar.make(coordinatorRoot, "Application deleted", Snackbar.LENGTH_LONG)
                        .setAction("UNDO", v -> applicationsRef.child(id).setValue(application))
                        .show())
                .addOnFailureListener(e -> Toast.makeText(this, "Delete failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void goToLogin() {
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (applicationsRef != null && valueEventListener != null) {
            applicationsRef.removeEventListener(valueEventListener);
        }
    }
}
