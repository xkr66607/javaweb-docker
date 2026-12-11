package campus.training;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.apache.ibatis.annotations.*;
import java.util.List;
import static campus.training.Model.*;
import static campus.training.Contracts.*;

@Mapper interface Users extends BaseMapper<User> {}
@Mapper interface Classes extends BaseMapper<TrainingClass> {}
@Mapper interface Members extends BaseMapper<ClassMember> {
    @Select("""
        SELECT u.id, u.username, u.display_name, u.enabled FROM class_members m
        JOIN users u ON u.id=m.student_id WHERE m.class_id=#{id} ORDER BY u.id
        """)
    List<MemberView> members(long id);
}
@Mapper interface Tasks extends BaseMapper<Task> {}
@Mapper interface Claims extends BaseMapper<Claim> {}
@Mapper interface Submissions extends BaseMapper<Submission> {}
@Mapper interface Reviews extends BaseMapper<Review> {
    @Select("""
        SELECT r.* FROM task_reviews r JOIN submissions s ON s.id=r.submission_id
        WHERE s.claim_id=#{id} ORDER BY s.attempt
        """)
    List<Review> forClaim(long id);
}
@Mapper interface Logs extends BaseMapper<StatusLog> {
    @Select("""
        SELECT l.id, u.display_name AS actor_name, l.from_status, l.to_status, l.note, l.changed_at
        FROM status_logs l JOIN users u ON u.id=l.actor_id WHERE l.claim_id=#{id} ORDER BY l.id
        """)
    List<HistoryLog> forClaim(long id);
}
@Mapper interface ClaimQueries {
    IPage<ClaimView> search(IPage<ClaimView> page, @Param("student") Long student, @Param("teacher") Long teacher,
                            @Param("status") Status status, @Param("keyword") String keyword, @Param("late") Boolean late);
    ClaimView view(@Param("id") long id);
    List<SubmissionMetric> submissionMetrics(@Param("teacher") Long teacher);
    List<ScoreMetric> scoreMetrics(@Param("teacher") Long teacher);
}
