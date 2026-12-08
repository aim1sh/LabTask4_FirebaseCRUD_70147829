package edu.uol.internshiptracker;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ApplicationAdapter extends RecyclerView.Adapter<ApplicationAdapter.ViewHolder> {

    public interface OnApplicationActionListener {
        void onApplicationClick(InternshipApplication application);
        void onApplicationLongClick(InternshipApplication application);
    }

    private final List<InternshipApplication> applications;
    private final OnApplicationActionListener listener;

    public ApplicationAdapter(List<InternshipApplication> applications, OnApplicationActionListener listener) {
        this.applications = applications;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_application, parent, false);
        return new ViewHolder(view, applications, listener);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        InternshipApplication app = applications.get(position);
        holder.tvCompany.setText(app.getCompany());
        holder.tvRole.setText(app.getRole());
        holder.tvAppliedOn.setText("Applied on: " + (app.getAppliedOn() != null ? app.getAppliedOn() : ""));

        String status = app.getStatus() != null ? app.getStatus() : "Applied";
        holder.tvStatus.setText(status);
        applyStatusStyle(holder.tvStatus, status);
    }

    @Override
    public int getItemCount() {
        return applications.size();
    }

    private static void applyStatusStyle(TextView tvStatus, String status) {
        Context context = tvStatus.getContext();
        int bgColorRes;
        int textColorRes;
        switch (status) {
            case "Interview":
                bgColorRes = R.color.statusInterviewBg;
                textColorRes = R.color.statusInterviewText;
                break;
            case "Offer":
                bgColorRes = R.color.statusOfferBg;
                textColorRes = R.color.statusOfferText;
                break;
            case "Rejected":
                bgColorRes = R.color.statusRejectedBg;
                textColorRes = R.color.statusRejectedText;
                break;
            default:
                bgColorRes = R.color.statusAppliedBg;
                textColorRes = R.color.statusAppliedText;
                break;
        }
        tvStatus.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(context, bgColorRes)));
        tvStatus.setTextColor(ContextCompat.getColor(context, textColorRes));
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvCompany;
        final TextView tvRole;
        final TextView tvStatus;
        final TextView tvAppliedOn;

        public ViewHolder(@NonNull View itemView,
                          List<InternshipApplication> applications,
                          OnApplicationActionListener listener) {
            super(itemView);
            tvCompany = itemView.findViewById(R.id.tvCompany);
            tvRole = itemView.findViewById(R.id.tvRole);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvAppliedOn = itemView.findViewById(R.id.tvAppliedOn);

            itemView.setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && listener != null) {
                    listener.onApplicationClick(applications.get(pos));
                }
            });

            itemView.setOnLongClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && listener != null) {
                    listener.onApplicationLongClick(applications.get(pos));
                    return true;
                }
                return false;
            });
        }
    }
}
