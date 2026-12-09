package campus.training;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.LocalDateTime;

public final class Model {
    private Model() {}
    public enum Role { ADMIN, TEACHER, STUDENT }
    public enum TaskStatus { DRAFT, PUBLISHED }
    public enum Status { CLAIMED, SUBMITTED, IN_REVIEW, RETURNED, REVIEWED, ARCHIVED }
    public enum Decision { RETURN, SCORE }

    @TableName("users")
    public static class User {
        @TableId(type = IdType.AUTO) public Long id;
        public String username;
        public String displayName;
        @JsonIgnore public String passwordHash;
        public Role role;
        public Boolean enabled;
    }
    @TableName("training_classes")
    public static class TrainingClass {
        @TableId(type = IdType.AUTO) public Long id;
        public String name;
        public Long teacherId;
    }
    @TableName("class_members")
    public static class ClassMember {
        @TableId(type = IdType.AUTO) public Long id;
        public Long classId;
        public Long studentId;
    }
    @TableName("training_tasks")
    public static class Task {
        @TableId(type = IdType.AUTO) public Long id;
        public Long classId;
        public Long createdBy;
        public String title;
        public String description;
        public LocalDateTime deadline;
        public LocalDateTime publishedAt;
        public TaskStatus status;
        public Integer version;
    }
    @TableName("task_claims")
    public static class Claim {
        @TableId(type = IdType.AUTO) public Long id;
        public Long taskId;
        public Long studentId;
        public Status status;
        public Integer attempt;
        public Integer finalScore;
        public Integer version;
        public LocalDateTime claimedAt;
        public LocalDateTime updatedAt;
    }
    @TableName("submissions")
    public static class Submission {
        @TableId(type = IdType.AUTO) public Long id;
        public Long claimId;
        public Integer attempt;
        public String content;
        public String resourceUrl;
        public Boolean late;
        public LocalDateTime submittedAt;
    }
    @TableName("task_reviews")
    public static class Review {
        @TableId(type = IdType.AUTO) public Long id;
        public Long submissionId;
        public Long teacherId;
        public Decision decision;
        public Integer score;
        public String feedback;
        public LocalDateTime reviewedAt;
    }
    @TableName("status_logs")
    public static class StatusLog {
        @TableId(type = IdType.AUTO) public Long id;
        public Long claimId;
        public Long actorId;
        public Status fromStatus;
        public Status toStatus;
        public String note;
        public LocalDateTime changedAt;
    }
}
