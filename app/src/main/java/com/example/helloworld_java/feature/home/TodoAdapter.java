package com.example.helloworld_java.feature.home;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.helloworld_java.R;
import com.example.helloworld_java.data.local.entity.TodoTask;

import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.Objects;

/**
 * 待办列表适配器。
 *
 * <p>继承 {@link ListAdapter} 而不是裸的 RecyclerView.Adapter：
 * 调用方只需 {@code submitList(新列表)}，DiffUtil 会在后台线程比较新旧列表，
 * 只刷新真正变化的行，并自带增删动画。</p>
 */
public class TodoAdapter extends ListAdapter<TodoTask, TodoAdapter.TaskViewHolder> {

    /** 告诉 DiffUtil：什么算“同一个任务”，什么算“内容没变” */
    private static final DiffUtil.ItemCallback<TodoTask> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<TodoTask>() {
                @Override
                public boolean areItemsTheSame(@NonNull TodoTask oldItem, @NonNull TodoTask newItem) {
                    // 同一个 id = 同一个任务（即使位置变了、内容变了）
                    return oldItem.getId() == newItem.getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull TodoTask oldItem, @NonNull TodoTask newItem) {
                    // 所有显示在界面上的字段都要比，漏一个就会出现“数据变了但界面没变”
                    return oldItem.isCompleted() == newItem.isCompleted()
                            && oldItem.isHasReminder() == newItem.isHasReminder()
                            && oldItem.getPriority() == newItem.getPriority()
                            && Objects.equals(oldItem.getTitle(), newItem.getTitle())
                            && Objects.equals(oldItem.getDescription(), newItem.getDescription())
                            && Objects.equals(oldItem.getCategory(), newItem.getCategory())
                            && Objects.equals(oldItem.getDueDate(), newItem.getDueDate())
                            && Objects.equals(oldItem.getReminderTime(), newItem.getReminderTime());
                }
            };

    public interface OnTaskClickListener {
        void onTaskClick(TodoTask task);

        void onTaskComplete(TodoTask task, boolean isCompleted);
    }

    private final OnTaskClickListener listener;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("MM月dd日 HH:mm", Locale.CHINA);

    public TodoAdapter(OnTaskClickListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_task, parent, false);
        return new TaskViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    public class TaskViewHolder extends RecyclerView.ViewHolder {
        private final CheckBox cbCompleted;
        private final TextView tvTaskTitle;
        private final TextView tvTaskDescription;
        private final TextView tvDueDate;
        private final TextView tvTaskCategory;
        private final ImageView ivPriority;
        private final ImageView ivReminder;

        public TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            cbCompleted = itemView.findViewById(R.id.cb_completed);
            tvTaskTitle = itemView.findViewById(R.id.tv_task_title);
            tvTaskCategory = itemView.findViewById(R.id.tv_task_category);
            tvTaskDescription = itemView.findViewById(R.id.tv_task_description);
            tvDueDate = itemView.findViewById(R.id.tv_due_date);
            ivPriority = itemView.findViewById(R.id.iv_priority);
            ivReminder = itemView.findViewById(R.id.iv_reminder);
            setupClickListeners();
        }

        private void setupClickListeners() {
            itemView.setOnClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (listener != null && position != RecyclerView.NO_POSITION) {
                    listener.onTaskClick(getItem(position));
                }
            });
        }

        public void bind(TodoTask task) {
            // 先摘掉监听，避免复用时 setChecked 触发一次假的“完成”回调
            cbCompleted.setOnCheckedChangeListener(null);
            cbCompleted.setChecked(task.isCompleted());
            cbCompleted.setOnCheckedChangeListener((buttonView, isChecked) -> {
                int position = getBindingAdapterPosition();
                if (listener != null && position != RecyclerView.NO_POSITION) {
                    listener.onTaskComplete(getItem(position), isChecked);
                }
            });

            tvTaskTitle.setText(task.getTitle());
            tvTaskDescription.setText(task.getDescription());
            if (task.getDueDate() != null) {
                tvDueDate.setText(dateFormat.format(task.getDueDate()));
            } else {
                tvDueDate.setText("无截止日期");
            }
            setPriorityColor(task.getPriority());
            ivReminder.setVisibility(task.isHasReminder() ? View.VISIBLE : View.GONE);
            if (task.getCategory() != null && !task.getCategory().isEmpty()) {
                tvTaskCategory.setText(task.getCategory());
                tvTaskCategory.setVisibility(View.VISIBLE);
            } else {
                tvTaskCategory.setVisibility(View.GONE);
            }
            float alpha = task.isCompleted() ? 0.5f : 1.0f;
            tvTaskTitle.setAlpha(alpha);
            tvTaskDescription.setAlpha(alpha);
            tvDueDate.setAlpha(alpha);
            tvTaskCategory.setAlpha(alpha);
        }

        private void setPriorityColor(int priority) {
            switch (priority) {
                case 3: // 高优先级
                    ivPriority.setColorFilter(itemView.getContext().getColor(android.R.color.holo_red_light));
                    break;
                case 2: // 中优先级
                    ivPriority.setColorFilter(itemView.getContext().getColor(android.R.color.holo_orange_light));
                    break;
                case 1: // 低优先级
                default:
                    ivPriority.setColorFilter(itemView.getContext().getColor(android.R.color.holo_green_light));
                    break;
            }
        }
    }
}
