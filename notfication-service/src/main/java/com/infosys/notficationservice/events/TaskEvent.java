package com.infosys.notficationservice.events;

import java.time.LocalDateTime;
import java.util.Map;

public class TaskEvent {
    public enum Type { CREATED, UPDATED, DELETED }

    private Type type;
    private String usId;
    private String taskId;
    private String summary;
    private Map<String, Object> payload;
    private LocalDateTime timestamp;

    public TaskEvent() {}

    public TaskEvent(Type type, String usId, String taskId, String summary, Map<String, Object> payload) {
        this.type = type;
        this.usId = usId;
        this.taskId = taskId;
        this.summary = summary;
        this.payload = payload;
        this.timestamp = LocalDateTime.now();
    }

    public Type getType() { return type; }
    public void setType(Type type) { this.type = type; }
    public String getUsId() { return usId; }
    public void setUsId(String usId) { this.usId = usId; }
    public String getTaskId() { return taskId; }
    public void setTaskId(String taskId) { this.taskId = taskId; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public Map<String, Object> getPayload() { return payload; }
    public void setPayload(Map<String, Object> payload) { this.payload = payload; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

    @Override
    public String toString() {
        return "TaskEvent{" +
                "type=" + type +
                ", usId='" + usId + '\'' +
                ", taskId='" + taskId + '\'' +
                ", summary='" + summary + '\'' +
                ", payload=" + payload +
                ", timestamp=" + timestamp +
                '}';
    }
}
