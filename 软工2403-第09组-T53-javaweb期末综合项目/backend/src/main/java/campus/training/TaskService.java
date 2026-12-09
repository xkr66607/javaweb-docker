package campus.training;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import static campus.training.Contracts.*;
import static campus.training.Model.*;

@Service
class TaskService {
    private static final Logger log = LoggerFactory.getLogger(TaskService.class);

    private final Tasks tasks;
    private final DirectoryService directory;

    TaskService(Tasks tasks, DirectoryService directory) {
        this.tasks = tasks;
        this.directory = directory;
    }

    PageResult<Task> tasks(Actor actor, long page, long size, Long classId, TaskStatus status, String keyword) {
        var query = new QueryWrapper<Task>()
                .eq(classId != null, "class_id", classId)
                .like(keyword != null && !keyword.isBlank(), "title", keyword).orderByDesc("id");
        if (actor.role() == Role.TEACHER) {
            query.eq(status != null, "status", status)
                 .apply("EXISTS (SELECT 1 FROM training_classes k WHERE k.id=training_tasks.class_id AND k.teacher_id={0})", actor.id());
        } else if (actor.role() == Role.STUDENT) {
            // 学生只可见已发布任务：状态条件固定为 PUBLISHED，避免与入参 status 重复拼接
            query.eq("status", TaskStatus.PUBLISHED)
                 .apply("EXISTS (SELECT 1 FROM class_members m WHERE m.class_id=training_tasks.class_id AND m.student_id={0})", actor.id());
        } else {
            query.eq(status != null, "status", status);
        }
        return PageResult.from(tasks.selectPage(new Page<>(page, size), query));
    }

    Task detail(Actor actor, long id) {
        var task = tasks.selectById(id);
        if (task == null) throw Api.missing("任务");
        directory.classFor(actor, task.classId);
        if (actor.role() == Role.STUDENT && task.status != TaskStatus.PUBLISHED) throw Api.missing("任务");
        return task;
    }

    Task create(Actor actor, TaskInput input) {
        directory.classFor(actor, input.classId());
        var task = new Task();
        task.classId = input.classId();
        task.createdBy = actor.id();
        task.title = input.title().strip();
        task.description = input.description().strip();
        task.deadline = input.deadline();
        task.status = TaskStatus.DRAFT;
        task.version = 0;
        tasks.insert(task);
        log.info("task created taskId={} classId={} operator={}", task.id, task.classId, actor.id());
        return task;
    }

    Task edit(Actor actor, long id, TaskInput input) {
        var task = detail(actor, id);
        requireDraft(task);
        directory.classFor(actor, input.classId());
        int updated = tasks.update(null, draftVersion(task).set("class_id", input.classId())
                .set("title", input.title().strip()).set("description", input.description().strip())
                .set("deadline", input.deadline()));
        if (updated != 1) throw Api.conflict("任务已变更，请刷新后重试");
        log.info("task updated taskId={} operator={}", id, actor.id());
        return detail(actor, id);
    }

    Task publish(Actor actor, long id) {
        var task = detail(actor, id);
        requireDraft(task);
        LocalDateTime now = utcNow();
        if (!task.deadline.isAfter(now)) throw Api.invalid("发布时截止时间必须晚于当前时间");
        if (tasks.update(null, draftVersion(task).set("status", TaskStatus.PUBLISHED).set("published_at", now)) != 1) {
            log.warn("task publish conflict taskId={} operator={} version={}", id, actor.id(), task.version);
            throw Api.conflict("任务已变更，请刷新后重试");
        }
        log.info("task published taskId={} operator={} deadline={}", id, actor.id(), task.deadline);
        return detail(actor, id);
    }

    private UpdateWrapper<Task> draftVersion(Task task) {
        return new UpdateWrapper<Task>().eq("id", task.id).eq("version", task.version)
                .eq("status", TaskStatus.DRAFT).set("version", task.version + 1);
    }

    private void requireDraft(Task task) {
        if (task.status != TaskStatus.DRAFT) {
            log.warn("task state conflict taskId={} status={}", task.id, task.status);
            throw Api.conflict("已发布任务不可编辑或重复发布");
        }
    }

    static LocalDateTime utcNow() { return LocalDateTime.now(ZoneOffset.UTC); }
}
