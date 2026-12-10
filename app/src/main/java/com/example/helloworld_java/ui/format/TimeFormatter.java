package com.example.helloworld_java.ui.format;

import android.content.Context;

import com.example.helloworld_java.R;

/**
 * 时间/时长的展示格式。
 *
 * <p>为什么放在 ui 层：这些方法产出的是“给人看的字符串”（如 {@code 25分钟}、
 * {@code 14:00 - 14:25}）。实体类只该管数据，格式化是显示层的事；
 * 以前它长在 {@code PomodoroRecord} 里，等于让数据模型知道了界面长什么样。</p>
 *
 * <p><b>为什么 duration 需要 Context</b>：单位“分钟/小时”是要翻译的文案，
 * 必须从 {@code strings.xml} 取，才能跟着语言切换一起变。
 * 纯粹拼数字（{@code timeRange}）则不需要 Context。</p>
 */
public final class TimeFormatter {

    private TimeFormatter() {
    }

    /** 毫秒 → “37分钟” / “2小时5分钟”（按当前语言） */
    public static String duration(Context context, long millis) {
        long minutes = millis / (60 * 1000);
        if (minutes < 60) {
            return context.getString(R.string.duration_minutes, (int) minutes);
        }
        long hours = minutes / 60;
        long restMinutes = minutes % 60;
        return context.getString(R.string.duration_hours_minutes, (int) hours, (int) restMinutes);
    }

    /** 毫秒 → 分钟数（列表里只显示整数分钟） */
    public static int durationMinutes(long millis) {
        return (int) (millis / (60 * 1000));
    }

    /** "14:00:00" + "14:25:00" → "14:00 - 14:25" */
    public static String timeRange(String startTime, String endTime) {
        return shortTime(startTime) + " - " + shortTime(endTime);
    }

    private static String shortTime(String time) {
        if (time != null && time.length() >= 5) {
            return time.substring(0, 5);
        }
        return time == null ? "" : time;
    }
}
