package com.example.helloworld_java.ui.fragment;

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
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.helloworld_java.R;
import com.example.helloworld_java.adapter.TodoAdapter;
import com.example.helloworld_java.data.local.entity.TodoTask;
import com.example.helloworld_java.ui.activity.WebViewActivity;
import com.example.helloworld_java.ui.dialog.AddTaskDialog;
import com.example.helloworld_java.viewmodel.HomeViewModel;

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
public class HomeFragment extends Fragment implements TodoAdapter.OnTaskClickListener {

    private RecyclerView recyclerTasks;
    private TodoAdapter todoAdapter;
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
                        Toast.makeText(requireContext(), "需要开启通知权限才能接收任务提醒", Toast.LENGTH_SHORT).show();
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
        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);
        observeViewModel();
        checkNotificationPermission();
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
        todoAdapter = new TodoAdapter(this);
        recyclerTasks.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerTasks.setAdapter(todoAdapter);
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
    }

    /* ---------------- 列表交互 ---------------- */

    @Override
    public void onTaskClick(TodoTask task) {
        AddTaskDialog dialog = new AddTaskDialog();
        // 传副本：对话框会改字段，别把列表里正在被 DiffUtil 比较的对象改脏
        dialog.setTaskToEdit(task.copy());
        dialog.setOnTaskSavedListener(viewModel::saveTask);
        dialog.show(getParentFragmentManager(), "EditTaskDialog");
    }

    @Override
    public void onTaskComplete(TodoTask task, boolean isCompleted) {
        viewModel.setCompleted(task, isCompleted);
    }

    private void showAddTaskDialog() {
        AddTaskDialog dialog = new AddTaskDialog();
        dialog.setOnTaskSavedListener(viewModel::saveTask);
        dialog.show(getParentFragmentManager(), "AddTaskDialog");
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
