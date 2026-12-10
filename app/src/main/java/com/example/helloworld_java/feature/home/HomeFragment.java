package com.example.helloworld_java.feature.home;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.helloworld_java.R;
import com.example.helloworld_java.di.ViewModelFactory;
import com.example.helloworld_java.ui.text.UiText;
import com.example.helloworld_java.feature.home.TaskAdapter;
import com.example.helloworld_java.data.local.entity.TodoTask;
import com.example.helloworld_java.data.repository.TodoRepository;
import com.example.helloworld_java.data.platform.reminder.AndroidReminderGateway;
import com.example.helloworld_java.data.platform.reminder.ReminderScheduler;
import com.example.helloworld_java.feature.web.WebViewActivity;
import com.example.helloworld_java.feature.home.TaskEditorDialog;
import com.example.helloworld_java.feature.home.HomeViewModel;
import com.google.android.material.snackbar.Snackbar;

/**
 * 待办列表界面。
 *
 * <p>经过 MVVM 改造后，这里只剩下三类代码：</p>
 * <ol>
 *   <li>找控件、注册点击；</li>
 *   <li>观察 {@link HomeViewModel#getUiState()}，把状态画到界面上；</li>
 *   <li>把用户操作转发给 ViewModel。</li>
 * </ol>
 *
 * <p>数据库、线程、刷新逻辑全部不在这里了。</p>
 */
public class HomeFragment extends Fragment implements TaskAdapter.OnTaskClickListener {

    private RecyclerView recyclerTasks;
    private TaskAdapter todoAdapter;
    private ImageButton btnAddTask;
    private ImageButton btnSearch;
    private Button btnAddFirstTask;
    private TextView tvPendingCount;
    private TextView tvCompletedCount;
    private View layoutEmpty;

    private HomeViewModel viewModel;

    private ActivityResultLauncher<String> requestNotificationPermissionLauncher;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestNotificationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (!isGranted) {
                        Toast.makeText(requireContext(), R.string.notification_permission_needed, Toast.LENGTH_SHORT).show();
                    }
                }
        );
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);
        initViews(view);
        bindButtonClicks();
        setupRecyclerView();
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // 组合根：在这里决定 ViewModel 用哪个仓库、哪个提醒实现
        viewModel = new ViewModelProvider(this,
                ViewModelFactory.of(() -> new HomeViewModel(
                        TodoRepository.getInstance(requireContext()),
                        new AndroidReminderGateway(requireContext()))))
                .get(HomeViewModel.class);
        observeViewModel();
        listenTaskEditorResult();
        checkNotificationPermission();
    }

    /**
     * 接收编辑弹窗回传的任务。
     *
     * <p>用 Fragment Result 而不是给弹窗挂 listener：弹窗在转屏后会被系统重建，
     * listener 字段是 null，点保存就会静默失败；Fragment Result 走的是
     * FragmentManager，重建后依然能送达。</p>
     */
    private void listenTaskEditorResult() {
        getParentFragmentManager().setFragmentResultListener(
                TaskEditorDialog.REQUEST_KEY, this, (requestKey, result) -> {
                    TodoTask task = (TodoTask) result.getSerializable(TaskEditorDialog.RESULT_TASK);
                    if (task != null) {
                        viewModel.saveTask(task);
                    }
                });
    }

    private void initViews(View view) {
        recyclerTasks = view.findViewById(R.id.recycler_tasks);
        btnAddTask = view.findViewById(R.id.btn_add_task);
        btnSearch = view.findViewById(R.id.btn_search);
        btnAddFirstTask = view.findViewById(R.id.btn_add_first_task);
        tvPendingCount = view.findViewById(R.id.tv_pending_count);
        tvCompletedCount = view.findViewById(R.id.tv_completed_count);
        layoutEmpty = view.findViewById(R.id.layout_empty);
    }

    private void bindButtonClicks() {
        btnAddTask.setOnClickListener(v -> showAddTaskDialog());
        btnAddFirstTask.setOnClickListener(v -> showAddTaskDialog());
        btnSearch.setOnClickListener(v -> startActivity(new Intent(requireContext(), WebViewActivity.class)));
    }

    private void setupRecyclerView() {
        todoAdapter = new TaskAdapter(this);
        recyclerTasks.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerTasks.setAdapter(todoAdapter);
        setupSwipeToDelete();
    }

    /** 左滑删除：滑动后立即删库，底部给 4 秒“撤销”机会 */
    private void setupSwipeToDelete() {
        ItemTouchHelper.SimpleCallback callback =
                new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {
                    @Override
                    public boolean onMove(@NonNull RecyclerView recyclerView,
                                          @NonNull RecyclerView.ViewHolder viewHolder,
                                          @NonNull RecyclerView.ViewHolder target) {
                        return false;
                    }

                    @Override
                    public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                        int position = viewHolder.getBindingAdapterPosition();
                        if (position == RecyclerView.NO_POSITION
                                || position >= todoAdapter.getCurrentList().size()) {
                            return;
                        }
                        TodoTask task = todoAdapter.getCurrentList().get(position);
                        // 删除是异步的，先把被滑走的那一行复位，避免它停在空白状态
                        todoAdapter.notifyItemChanged(position);
                        viewModel.deleteTask(task);
                        showUndoBar(task);
                    }
                };
        new ItemTouchHelper(callback).attachToRecyclerView(recyclerTasks);
    }

    private void showUndoBar(TodoTask task) {
        Snackbar.make(requireView(),
                        getString(R.string.deleted_prefix, task.getTitle()),
                        Snackbar.LENGTH_LONG)
                .setAction(R.string.undo, v -> viewModel.restoreTask(task))
                .show();
    }

    /** 唯一的渲染入口：状态变了就重画，不再手动 loadTasks() */
    private void observeViewModel() {
        viewModel.getUiState().observe(getViewLifecycleOwner(), state -> {
            todoAdapter.submitList(state.tasks);
            tvPendingCount.setText(String.valueOf(state.pendingCount));
            tvCompletedCount.setText(String.valueOf(state.completedCount));

            boolean empty = state.isEmpty();
            layoutEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
            recyclerTasks.setVisibility(empty ? View.GONE : View.VISIBLE);
        });

        // 任务已经存好，只是系统不让排精确闹钟 —— 提示一次，让用户决定去不去授权
        viewModel.getExactAlarmPermissionEvent().observe(getViewLifecycleOwner(), event -> {
            Boolean needed = event == null ? null : event.getContentIfNotHandled();
            if (needed == null || !needed) {
                return;
            }
            showExactAlarmPermissionDialog();
        });

        viewModel.getMessage().observe(getViewLifecycleOwner(), event -> {
            UiText text = event == null ? null : event.getContentIfNotHandled();
            if (text != null) {
                Toast.makeText(requireContext(), text.resolve(requireContext()), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showExactAlarmPermissionDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.exact_alarm_dialog_title)
                .setMessage(R.string.exact_alarm_dialog_message)
                .setPositiveButton(R.string.go_enable, (dialog, which) -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        startActivity(ReminderScheduler.buildExactAlarmPermissionIntent(requireContext()));
                    }
                })
                .setNegativeButton(R.string.not_now, null)
                .show();
    }

    /* ---------------- 列表交互 ---------------- */

    @Override
    public void onTaskClick(TodoTask task) {
        // 传副本：对话框会改字段，别把列表里正在被 DiffUtil 比较的对象改脏
        TaskEditorDialog.newInstance(task.copy())
                .show(getParentFragmentManager(), "TaskEditorDialog");
    }

    @Override
    public void onTaskComplete(TodoTask task, boolean isCompleted) {
        viewModel.setCompleted(task, isCompleted);
    }

    private void showAddTaskDialog() {
        TaskEditorDialog.newInstance(null)
                .show(getParentFragmentManager(), "TaskEditorDialog");
    }

    private void checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }
}
