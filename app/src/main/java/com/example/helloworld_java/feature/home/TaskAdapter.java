package com.example.helloworld_java.feature.home;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.helloworld_java.R;
import com.example.helloworld_java.data.local.entity.TodoTask;
import com.example.helloworld_java.databinding.ItemTaskBinding;

import java.text.SimpleDateFormat;
import java.util.Locale;

/**
 * 待办列表适配器。
 *
 * <p>继承 {@link ListAdapter} 而不是裸的 RecyclerView.Adapter：
 * 调用方只需 {@code submitList(新列表)}，DiffUtil 会在后台线程比较新旧列表，
 * 只刷新真正变化的行，并自带增删动画。</p>
 *
 * <p>绑定用 ViewBinding：{@link ItemTaskBinding} 由 item_task.xml 生成，
 * 字段类型与布局里的标签一致，改错类型编译期就会报错。</p>
 */
public class TaskAdapter extends ListAdapter<TodoTask, TaskAdapter.TaskViewHolder> {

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
                    // 比较规则写在 TodoTask.equals() 里：实体加字段时只需要维护一处，
                    // 不会再出现“数据变了但界面没变”这种漏字段的 bug
                    return oldItem.equals(newItem);
                }
            };

    public interface OnTaskClickListener {
        void onTaskClick(TodoTask task);

        void onTaskComplete(TodoTask task, boolean isCompleted);
    }

    private final OnTaskClickListener listener;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("MM月dd日 HH:mm", Locale.CHINA);

    public TaskAdapter(OnTaskClickListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemTaskBinding binding = ItemTaskBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new TaskViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    public class TaskViewHolder extends RecyclerView.ViewHolder {
        private final ItemTaskBinding binding;

        public TaskViewHolder(@NonNull ItemTaskBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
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
            binding.cbCompleted.setOnCheckedChangeListener(null);
            binding.cbCompleted.setChecked(task.isCompleted());
            binding.cbCompleted.setOnCheckedChangeListener((buttonView, isChecked) -> {
                int position = getBindingAdapterPosition();
                if (listener != null && position != RecyclerView.NO_POSITION) {
                    listener.onTaskComplete(getItem(position), isChecked);
                }
            });

            binding.tvTaskTitle.setText(task.getTitle());
            binding.tvTaskDescription.setText(task.getDescription());
            if (task.getDueDate() != null) {
                binding.tvDueDate.setText(dateFormat.format(task.getDueDate()));
            } else {
                binding.tvDueDate.setText(R.string.no_due_date);
            }
            setPriorityColor(task.getPriority());
            binding.ivReminder.setVisibility(task.isHasReminder() ? View.VISIBLE : View.GONE);
            if (task.getCategory() != null && !task.getCategory().isEmpty()) {
                binding.tvTaskCategory.setText(task.getCategory());
                binding.tvTaskCategory.setVisibility(View.VISIBLE);
            } else {
                binding.tvTaskCategory.setVisibility(View.GONE);
            }
            float alpha = task.isCompleted() ? 0.5f : 1.0f;
            binding.tvTaskTitle.setAlpha(alpha);
            binding.tvTaskDescription.setAlpha(alpha);
            binding.tvDueDate.setAlpha(alpha);
            binding.tvTaskCategory.setAlpha(alpha);
            binding.ivPriority.setAlpha(alpha);
        }

        private void setPriorityColor(int priority) {
            switch (priority) {
                case 3: // 高优先级
                    binding.ivPriority.setColorFilter(
                            itemView.getContext().getColor(android.R.color.holo_red_light));
                    break;
                case 2: // 中优先级
                    binding.ivPriority.setColorFilter(
                            itemView.getContext().getColor(android.R.color.holo_orange_light));
                    break;
                case 1: // 低优先级
                default:
                    binding.ivPriority.setColorFilter(
                            itemView.getContext().getColor(android.R.color.holo_green_light));
                    break;
            }
        }
    }
}
