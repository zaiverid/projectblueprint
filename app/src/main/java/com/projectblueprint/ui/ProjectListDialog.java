package com.projectblueprint.ui;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.projectblueprint.R;
import com.projectblueprint.storage.BlueprintProject;

import java.util.List;

/**
 * Windows 98 file-browser dialog displaying locally saved Room Blueprint projects.
 */
public class ProjectListDialog extends Dialog {

    public interface ProjectActionListener {
        void onOpenProject(BlueprintProject project);
        void onDeleteProject(BlueprintProject project);
        void onNewBlankProject();
    }

    private final List<BlueprintProject> projects;
    private final ProjectActionListener listener;
    private ProjectAdapter adapter;
    private TextView txtEmpty;

    public ProjectListDialog(@NonNull Context context, List<BlueprintProject> projects, ProjectActionListener listener) {
        super(context);
        this.projects = projects;
        this.listener = listener;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_projects);
        if (getWindow() != null) {
            getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        RecyclerView recyclerView = findViewById(R.id.recycler_projects);
        txtEmpty = findViewById(R.id.txt_projects_empty);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new ProjectAdapter();
        recyclerView.setAdapter(adapter);
        updateEmptyState();

        findViewById(R.id.btn_projects_close).setOnClickListener(v -> dismiss());
        findViewById(R.id.btn_projects_cancel).setOnClickListener(v -> dismiss());
        findViewById(R.id.btn_project_new_blank).setOnClickListener(v -> {
            if (listener != null) listener.onNewBlankProject();
            dismiss();
        });
    }

    private void updateEmptyState() {
        txtEmpty.setVisibility(projects.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private class ProjectAdapter extends RecyclerView.Adapter<ProjectAdapter.Holder> {
        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_project_row, parent, false);
            return new Holder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            BlueprintProject item = projects.get(position);
            holder.txtName.setText(item.name);
            holder.txtMeta.setText(getContext().getString(R.string.project_meta_format, item.nodeCount, item.connectorCount));
            holder.btnOpen.setOnClickListener(v -> {
                if (listener != null) listener.onOpenProject(item);
                dismiss();
            });
            holder.btnDelete.setOnClickListener(v -> {
                int idx = holder.getBindingAdapterPosition();
                if (idx != RecyclerView.NO_POSITION) {
                    BlueprintProject removed = projects.remove(idx);
                    notifyItemRemoved(idx);
                    updateEmptyState();
                    if (listener != null) listener.onDeleteProject(removed);
                }
            });
        }

        @Override
        public int getItemCount() {
            return projects.size();
        }

        class Holder extends RecyclerView.ViewHolder {
            final TextView txtName;
            final TextView txtMeta;
            final Button btnOpen;
            final Button btnDelete;

            Holder(@NonNull View itemView) {
                super(itemView);
                txtName = itemView.findViewById(R.id.txt_project_name);
                txtMeta = itemView.findViewById(R.id.txt_project_meta);
                btnOpen = itemView.findViewById(R.id.btn_row_open);
                btnDelete = itemView.findViewById(R.id.btn_row_delete);
            }
        }
    }
}
