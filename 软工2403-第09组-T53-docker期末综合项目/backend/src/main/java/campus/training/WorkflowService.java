package campus.training;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static campus.training.Contracts.*;
import static campus.training.Model.*;
import static campus.training.TaskService.utcNow;

@Service
class WorkflowService {
    private static final Logger log = LoggerFactory.getLogger(WorkflowService.class);

    private final TaskService tasks;
    private final Claims claims;
    private final Submissions submissions;
    private final Reviews reviews;
    private final Logs logs;
    private final ClaimQueries queries;

    WorkflowService(TaskService tasks, Claims claims, Submissions submissions, Reviews reviews, Logs logs, ClaimQueries queries) {
        this.tasks = tasks;
        this.claims = claims;
        this.submissions = submissions;
        this.reviews = reviews;
        this.logs = logs;
        this.queries = queries;
    }

    PageResult<ClaimView> mine(Actor actor, long page, long size, Status status, String keyword, Boolean late) {
        return PageResult.from(queries.search(new Page<>(page, size), actor.id(), null, status, keyword, late));
    }

    PageResult<ClaimView> queue(Actor actor, long page, long size, Status status, String keyword, Boolean late) {
        return PageResult.from(queries.search(new Page<>(page, size), null, teacherScope(actor), status, keyword, late));
    }

    ClaimView detail(Actor actor, long id) {
        scopedClaim(actor, id);
        return queries.view(id);
    }

    History history(Actor actor, long id) {
        scopedClaim(actor, id);
        return new History(submissions.selectList(new QueryWrapper<Submission>().eq("claim_id", id).orderByAsc("attempt")),
                           reviews.forClaim(id), logs.forClaim(id));
    }

    List<SubmissionMetric> submissionMetrics(Actor actor) { return queries.submissionMetrics(teacherScope(actor)); }
    List<ScoreMetric> scoreMetrics(Actor actor) { return queries.scoreMetrics(teacherScope(actor)); }

    @Transactional
    public ClaimView claim(Actor actor, long taskId) {
        var task = tasks.detail(actor, taskId);
        if (task.status != TaskStatus.PUBLISHED) throw Api.conflict("该任务尚未发布");
        if (claims.exists(new QueryWrapper<Claim>().eq("task_id", taskId).eq("student_id", actor.id()))) {
            log.warn("claim duplicated taskId={} actor={}", taskId, actor.id());
            throw Api.conflict("你已经领取过该任务，请到我的任务中查看");
        }
        var item = new Claim();
        item.taskId = taskId;
        item.studentId = actor.id();
        item.status = Status.CLAIMED;
        item.attempt = 0;
        item.version = 0;
        item.claimedAt = utcNow();
        item.updatedAt = item.claimedAt;
        claims.insert(item);
        recordTransition(item.id, actor, null, Status.CLAIMED, "学生领取", item.claimedAt);
        return queries.view(item.id);
    }

    @Transactional
    public ClaimView submit(Actor actor, long id, SubmissionInput input) {
        var claim = scopedClaim(actor, id);
        if (claim.status != Status.CLAIMED && claim.status != Status.RETURNED) {
            log.warn("submission rejected claimId={} actor={} status={}", id, actor.id(), claim.status);
            throw Api.conflict("当前状态不允许提交");
        }
        var now = utcNow();
        var task = tasks.detail(actor, claim.taskId);
        var submission = new Submission();
        submission.claimId = id;
        submission.attempt = claim.attempt + 1;
        submission.content = input.content().strip();
        submission.resourceUrl = input.resourceUrl() == null || input.resourceUrl().isBlank() ? null : input.resourceUrl().strip();
        submission.late = now.isAfter(task.deadline);
        submission.submittedAt = now;
        var update = transitionQuery(claim, Status.SUBMITTED, now).set("attempt", submission.attempt);
        updateOnce(update);
        submissions.insert(submission);
        var note = (submission.late ? "逾期提交" : "按时提交") + "第 " + submission.attempt + " 版成果";
        recordTransition(id, actor, claim.status, Status.SUBMITTED, note, now);
        log.info("submission accepted claimId={} actor={} attempt={} late={}", id, actor.id(), submission.attempt, submission.late);
        return queries.view(id);
    }

    @Transactional
    public ClaimView startReview(Actor actor, long id) {
        return move(actor, id, Status.SUBMITTED, Status.IN_REVIEW, "教师开始评审");
    }

    @Transactional
    public ClaimView returnForWork(Actor actor, long id, ReturnInput input) {
        return decide(actor, id, Status.RETURNED, Decision.RETURN, null, input.feedback().strip());
    }

    @Transactional
    public ClaimView score(Actor actor, long id, ScoreInput input) {
        return decide(actor, id, Status.REVIEWED, Decision.SCORE, input.score(), input.feedback().strip());
    }

    @Transactional
    public ClaimView archive(Actor actor, long id) {
        return move(actor, id, Status.REVIEWED, Status.ARCHIVED, "教师完成归档");
    }

    private ClaimView decide(Actor actor, long id, Status next, Decision decision, Integer score, String feedback) {
        var claim = scopedClaim(actor, id);
        requireStatus(claim, Status.IN_REVIEW);
        var now = utcNow();
        var submission = submissions.selectOne(new QueryWrapper<Submission>().eq("claim_id", id).eq("attempt", claim.attempt));
        if (submission == null) throw Api.conflict("当前版本的成果记录不存在");
        var update = transitionQuery(claim, next, now);
        if (score != null) update.set("final_score", score);
        updateOnce(update);
        var review = new Review();
        review.submissionId = submission.id;
        review.teacherId = actor.id();
        review.decision = decision;
        review.score = score;
        review.feedback = feedback;
        review.reviewedAt = now;
        reviews.insert(review);
        recordTransition(id, actor, claim.status, next, feedback, now);
        log.info("review decided claimId={} teacher={} decision={} score={}", id, actor.id(), decision, score);
        return queries.view(id);
    }

    private ClaimView move(Actor actor, long id, Status expected, Status next, String note) {
        var claim = scopedClaim(actor, id);
        requireStatus(claim, expected);
        var now = utcNow();
        updateOnce(transitionQuery(claim, next, now));
        recordTransition(id, actor, expected, next, note, now);
        return queries.view(id);
    }

    private Claim scopedClaim(Actor actor, long id) {
        var claim = claims.selectById(id);
        if (claim == null) throw Api.missing("领取单");
        if (actor.role() == Role.STUDENT && !Objects.equals(claim.studentId, actor.id())) {
            log.warn("claim access denied claimId={} actor={} owner={}", id, actor.id(), claim.studentId);
            throw Api.forbidden();
        }
        tasks.detail(actor, claim.taskId);
        return claim;
    }

    private UpdateWrapper<Claim> transitionQuery(Claim current, Status next, LocalDateTime now) {
        return new UpdateWrapper<Claim>().eq("id", current.id).eq("version", current.version).eq("status", current.status)
                .set("status", next).set("version", current.version + 1).set("updated_at", now);
    }

    private void updateOnce(UpdateWrapper<Claim> change) {
        if (claims.update(null, change) != 1) {
            log.warn("claim transition conflict reason=version_or_status_changed");
            throw Api.conflict("该领取单已更新，请刷新后重试");
        }
    }

    private void requireStatus(Claim claim, Status expected) {
        if (claim.status != expected) {
            log.warn("claim state conflict claimId={} expected={} actual={}", claim.id, expected, claim.status);
            throw Api.conflict("当前状态不允许此操作");
        }
    }

    private void recordTransition(long id, Actor actor, Status previous, Status next, String note, LocalDateTime time) {
        var entry = new StatusLog();
        entry.claimId = id;
        entry.actorId = actor.id();
        entry.fromStatus = previous;
        entry.toStatus = next;
        entry.note = note;
        entry.changedAt = time;
        logs.insert(entry);
        log.info("claim={} actor={} status={} -> {}", id, actor.id(), previous, next);
    }

    private Long teacherScope(Actor actor) { return actor.role() == Role.TEACHER ? actor.id() : null; }
}
