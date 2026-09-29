package com.mingle.dto;

import java.util.List;
import java.util.Map;

import com.mingle.type.CleanupTask;

import lombok.Data;

/**
 * 데이터 정리 작업 하나 (GET /api/admin/cleanup/tasks, /tasks/{key})
 *
 * rows는 미리보기(/tasks/{key})에서만 채운다 (목록에서는 null)
 */
@Data
public class CleanupTaskResponse {

    private String key;
    private String name;
    private String description;
    private String tables;
    private List<Integer> dayOptions;   // 비어 있으면 기준일 없음
    private int days;                   // 이 응답의 count / rows 기준일 (없으면 0)
    private boolean danger;
    private int count;                  // 지울 행 수
    private List<String> columns;
    private List<Map<String, Object>> rows;

    public static CleanupTaskResponse of(CleanupTask task, int days, int count) {

        CleanupTaskResponse response = new CleanupTaskResponse();
        response.key = task.name();
        response.name = task.getDisplayName();
        response.description = task.getDescription();
        response.tables = task.getTables();
        response.dayOptions = task.getDayOptions();
        response.days = days;
        response.danger = task.isDanger();
        response.count = count;
        response.columns = task.getPreviewColumns();
        return response;
    }
}
