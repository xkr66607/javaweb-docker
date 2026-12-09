package campus.training;

import com.baomidou.mybatisplus.core.metadata.IPage;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import static campus.training.Model.*;

public final class Contracts {
    private Contracts() {}
    public record Register(@NotBlank @Pattern(regexp = "[a-zA-Z0-9_]{3,24}") String username,
                           @NotBlank @Size(max = 40) String displayName,
                           @NotBlank @Size(min = 10, max = 72) String password) {}
    public record Login(@NotBlank @Size(max = 24) String username, @NotBlank @Size(max = 72) String password) {}
    public record Profile(long id, String username, String displayName, Role role) {
        static Profile from(User user) { return new Profile(user.id, user.username, user.displayName, user.role); }
    }
    public record Session(String token, Profile user) {}
    public record AccountStatus(@NotNull Boolean enabled) {}
    public record ClassInput(@NotBlank @Size(max = 80) String name, @NotNull @Positive Long teacherId) {}
    public record MemberInput(@NotNull @Positive Long studentId) {}
    public record TaskInput(@NotNull @Positive Long classId, @NotBlank @Size(max = 120) String title,
                            @NotBlank @Size(max = 4000) String description, @NotNull LocalDateTime deadline) {}
    public record SubmissionInput(@NotBlank @Size(max = 5000) String content,
                                  @Size(max = 512) @Pattern(regexp = "^$|^https?://[^\\s]+$") String resourceUrl) {}
    public record ReturnInput(@NotBlank @Size(max = 500) String feedback) {}
    public record ScoreInput(@NotNull @Min(0) @Max(100) Integer score, @NotBlank @Size(max = 500) String feedback) {}
    public record PageResult<T>(List<T> items, long total, long page, long size) {
        public static <T> PageResult<T> from(IPage<T> page) {
            return new PageResult<>(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
        }
    }
    public record ClaimView(Long id, Long taskId, String taskTitle, Long classId, String className,
                            Long studentId, String studentName, Status status, Integer attempt,
                            Integer finalScore, LocalDateTime deadline, Boolean late, LocalDateTime updatedAt) {}
    public record MemberView(Long id, String username, String displayName, Boolean enabled) {}
    public record HistoryLog(Long id, String actorName, Status fromStatus, Status toStatus,
                             String note, LocalDateTime changedAt) {}
    public record History(List<Submission> submissions, List<Review> reviews, List<HistoryLog> logs) {}
    public record SubmissionMetric(Long taskId, String taskTitle, Long claimCount, Long submittedCount, BigDecimal rate) {}
    public record ScoreMetric(Long taskId, String taskTitle, Long scoredCount, BigDecimal averageScore) {}
}
