package com.example.helloworld_java.feature.home;

import com.example.helloworld_java.databinding.DialogTaskEditorBinding;
import android.widget.Toast;
import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import java.util.Calendar;
import java.util.Date;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;


import com.example.helloworld_java.R;
import com.example.helloworld_java.data.local.entity.TodoTask;
import com.example.helloworld_java.domain.TaskRules;

import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.Objects;

/**
 * 新建 / 编辑任务的弹窗。
 *
 * <p>两个生命周期问题在这里被解决掉：</p>
 * <ol>
 *   <li><b>要编辑的任务怎么传进来</b>：用 {@link #newInstance(TodoTask)} 把任务放进
 *       Fragment 的 arguments（Bundle）。转屏后 Fragment 由系统重建，
 *       arguments 会自动还原；以前用 {@code setTaskToEdit()} 直接赋字段，
 *       重建后字段是 null，编辑框就变回“添加任务”了。</li>
 *   <li><b>保存结果怎么传出去</b>：用 Fragment Result API
 *       （{@code setFragmentResult}）。以前是给对话框挂一个 listener，
 *       重建后 listener 也没了，点保存会静默失败。</li>
 * </ol>
 *
 * <p>用户填了一半的内容（标题、描述、截止日期、提醒时间）在
 * {@link #onSaveInstanceState(Bundle)} 里保存，转屏后原样恢复。</p>
 */
public class TaskEditorDialog extends DialogFragment {
    private DialogTaskEditorBinding binding;

    /** 结果回传的“频道名”，发送方和接收方必须一致 */
    public static final String REQUEST_KEY = "task_editor_result";
    /** 结果 Bundle 里存放 {@link TodoTask} 的键 */
    public static final String RESULT_TASK = "result_task";

    private static final String ARG_TASK = "arg_task";
    private static final String STATE_DUE_DATE = "state_due_date";
    private static final String STATE_REMINDER_TIME = "state_reminder_time";
    private static final String STATE_TITLE = "state_title";
    private static final String STATE_DESCRIPTION = "state_description";

    private EditText etTitle, etDescription;
    private Spinner spinnerPriority, spinnerCategory;
    private TodoTask taskToEdit;
    private Button btnSetReminder;
    private Button btnSetDueDate;
    private Date dueDate;
    private Date reminderTime;
    private static final String DATE_FORMAT = "yyyy-MM-dd";
    private static final String DATETIME_FORMAT = "yyyy-MM-dd HH:mm";
    private final SimpleDateFormat dateFormatter = new SimpleDateFormat(DATE_FORMAT, Locale.getDefault());
    private final SimpleDateFormat datetimeFormatter = new SimpleDateFormat(DATETIME_FORMAT, Locale.getDefault());

    /**
     * 唯一的创建入口：把要编辑的任务放进 arguments。
     *
     * @param task 传 null 表示“新建任务”；编辑时请传副本（{@link TodoTask#copy()}），
     *             避免直接修改列表里正在被 DiffUtil 比较的对象
     */
    public static TaskEditorDialog newInstance(@Nullable TodoTask task) {
        TaskEditorDialog dialog = new TaskEditorDialog();
        Bundle args = new Bundle();
        if (task != null) {
            args.putSerializable(ARG_TASK, task);
        }
        dialog.setArguments(args);
        return dialog;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Bundle args = getArguments();
        if (args != null) {
            // 系统重建时 arguments 还在，taskToEdit 就能原样恢复
            taskToEdit = (TodoTask) args.getSerializable(ARG_TASK);
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        AlertDialog.Builder builder = new AlertDialog.Builder(getActivity());
        LayoutInflater inflater = requireActivity().getLayoutInflater();
        binding = DialogTaskEditorBinding.inflate(inflater);
        View view = binding.getRoot();
        initViews(view);
        bindButtonClick();
        setupSpinners();
        populateData(savedInstanceState);
        builder.setView(view)
                .setTitle(taskToEdit != null
                        ? R.string.dialog_title_edit_task
                        : R.string.dialog_title_add_task)
                .setPositiveButton(R.string.save, null)
                .setNegativeButton(R.string.cancel, (dialog, id) -> dismiss());
        AlertDialog dialog = builder.create();
        dialog.setOnShowListener(dialogInterface -> {
            Button positiveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            positiveButton.setOnClickListener(v -> attemptSaveTask());
        });
        return dialog;
    }

    /**
     * 转屏 / 分屏时保存用户已经填的内容。
     *
     * <p>为什么必须自己存：Dialog 里的 View 是代码创建的，系统不会像对 Activity
     * 的布局那样自动帮你保存整棵视图树的状态，重建后就是一张空表单。</p>
     */
    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (dueDate != null) {
            outState.putLong(STATE_DUE_DATE, dueDate.getTime());
        }
        if (reminderTime != null) {
            outState.putLong(STATE_REMINDER_TIME, reminderTime.getTime());
        }
        if (etTitle != null) {
            outState.putString(STATE_TITLE, etTitle.getText().toString());
        }
        if (etDescription != null) {
            outState.putString(STATE_DESCRIPTION, etDescription.getText().toString());
        }
    }

    private void initViews(View view) {
        etTitle = binding.etTitle;
        etDescription = binding.etDescription;
        spinnerPriority = binding.spinnerPriority;
        spinnerCategory = binding.spinnerCategory;
        btnSetDueDate = binding.btnSetDueDate;
        btnSetReminder = binding.btnSetReminder;
    }
    private void bindButtonClick(){
        btnSetDueDate.setOnClickListener(v -> showDatePicker());
        btnSetReminder.setOnClickListener(v -> showReminderPicker());
    }
    //下拉框
    private void setupSpinners() {
        ArrayAdapter<CharSequence> priorityAdapter = ArrayAdapter.createFromResource(requireContext(), R.array.priority_options, android.R.layout.simple_spinner_item);
        priorityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerPriority.setAdapter(priorityAdapter);
        ArrayAdapter<CharSequence> categoryAdapter = ArrayAdapter.createFromResource(requireContext(), R.array.category_options, android.R.layout.simple_spinner_item);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(categoryAdapter);
    }

    private void populateData(@Nullable Bundle savedInstanceState) {
        // 1. 转屏重建：优先恢复用户填到一半的内容
        if (savedInstanceState != null) {
            if (savedInstanceState.containsKey(STATE_DUE_DATE)) {
                dueDate = new Date(savedInstanceState.getLong(STATE_DUE_DATE));
            }
            if (savedInstanceState.containsKey(STATE_REMINDER_TIME)) {
                reminderTime = new Date(savedInstanceState.getLong(STATE_REMINDER_TIME));
            }
            etTitle.setText(savedInstanceState.getString(STATE_TITLE, ""));
            etDescription.setText(savedInstanceState.getString(STATE_DESCRIPTION, ""));
            updateButtonTexts();
            return;
        }

        // 2. 编辑已有任务：把字段填进控件
        if (taskToEdit != null) {
            etTitle.setText(taskToEdit.getTitle());
            etDescription.setText(taskToEdit.getDescription());
            spinnerPriority.setSelection(taskToEdit.getPriority() - 1);
            if (taskToEdit.getCategory() != null) {
                for (int i = 0; i < spinnerCategory.getCount(); i++) {
                    if (spinnerCategory.getItemAtPosition(i).equals(taskToEdit.getCategory())) {
                        spinnerCategory.setSelection(i);
                        break;
                    }
                }
            }
            dueDate = taskToEdit.getDueDate();
            reminderTime = taskToEdit.getReminderTime();
            updateButtonTexts();
        } else {
            // 3. 新建任务：默认截止日期为明天
            Calendar calendar = Calendar.getInstance();
            calendar.add(Calendar.DAY_OF_YEAR, 1);
            dueDate = calendar.getTime();
            updateButtonTexts();
        }
    }
    private void attemptSaveTask() {
        String title = etTitle.getText().toString().trim();
        // 校验规则在 TaskRules 里，多入口复用；它返回资源 ID，这里翻译成文字显示
        int titleError = TaskRules.validateTitle(title);
        if (titleError != TaskRules.NO_ERROR) {
            etTitle.setError(getString(titleError));
            return;
        }
        saveTask();
        dismiss();
    }
    private void saveTask() {
        String title = etTitle.getText().toString().trim();
        String description = etDescription.getText().toString().trim();
        int priority = spinnerPriority.getSelectedItemPosition() + 1;
        String category = spinnerCategory.getSelectedItem().toString();
        // 这里不再判断“精确闹钟权限”：本对话框只负责收集用户输入。
        // 权限不足时的降级与提示交给 HomeViewModel / HomeFragment 处理，
        // 这样即使用户没有授权，任务本身也能先被保存下来，不会白填一遍。
        TodoTask task;
        if (taskToEdit != null) {
            task = taskToEdit;
            task.setTitle(title);
            task.setDescription(description);
            task.setPriority(priority);
            task.setCategory(category);
            task.setDueDate(dueDate);
            task.setReminderTime(reminderTime);
            task.setHasReminder(reminderTime != null);
        } else {
            task = new TodoTask(title, description, dueDate, priority, category);
            task.setReminderTime(reminderTime);
            task.setHasReminder(reminderTime != null);
        }
        // 通过 Fragment Result 回传：不依赖“谁给我挂了 listener”，重建后依然可用
        Bundle result = new Bundle();
        result.putSerializable(RESULT_TASK, task);
        getParentFragmentManager().setFragmentResult(REQUEST_KEY, result);
    }
    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        if (dueDate != null) {
            calendar.setTime(dueDate);
        }
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH); //月份从 0 开始（0=1月，11=12月）
        int day = calendar.get(Calendar.DAY_OF_MONTH);
        DatePickerDialog datePickerDialog = new DatePickerDialog(requireContext(), (view, selectedYear, selectedMonth, selectedDay) -> {
                    calendar.set(selectedYear, selectedMonth, selectedDay);
                    dueDate = calendar.getTime();
                    updateButtonTexts();},
                    year,
                    month,
                    day
        );
        datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000); // 今天及以后
        datePickerDialog.show();
    }
    private void showReminderPicker() {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(Objects.requireNonNullElseGet(reminderTime, () -> dueDate != null ? dueDate : new Date()));
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(requireContext(), (dateView, selectedYear, selectedMonth, selectedDay) -> {
                    calendar.set(selectedYear, selectedMonth, selectedDay);
                    int hour = calendar.get(Calendar.HOUR_OF_DAY); // 24小时制
                    int minute = calendar.get(Calendar.MINUTE);
                    TimePickerDialog timePickerDialog = new TimePickerDialog(requireContext(), (timeView, selectedHour, selectedMinute) -> {
                                calendar.set(Calendar.HOUR_OF_DAY, selectedHour);
                                calendar.set(Calendar.MINUTE, selectedMinute);
                                calendar.set(Calendar.SECOND, 0); // 秒设为 0，避免精度问题
                                reminderTime = calendar.getTime();
                                int reminderError = TaskRules.validateReminderTime(reminderTime, new Date());
                                if (reminderError != TaskRules.NO_ERROR) {
                                    Toast.makeText(requireContext(), reminderError, Toast.LENGTH_SHORT).show();
                                    reminderTime = null;
                                    updateButtonTexts();
                                    return;
                                }
                                updateButtonTexts();
                            },
                            hour,
                            minute,
                            true // 是否使用 24 小时制（true=24小时制，false=12小时制）
                    );
                    timePickerDialog.show();
                },
                year,
                month,
                day
        );
        datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        datePickerDialog.show();
    }
    private void updateButtonTexts() {
        if (dueDate != null) {
            btnSetDueDate.setText(getString(R.string.due_date_format,
                    dateFormatter.format(dueDate)));
        } else {
            btnSetDueDate.setText(R.string.set_due_date);
        }
        if (reminderTime != null) {
            btnSetReminder.setText(getString(R.string.reminder_time_format,
                    datetimeFormatter.format(reminderTime)));
        } else {
            btnSetReminder.setText(R.string.set_reminder_time);
        }
    }
}
