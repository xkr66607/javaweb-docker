package campus.training;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import static campus.training.Api.Result;
import static campus.training.Contracts.*;
import static campus.training.Model.*;

@RestController
@RequestMapping("/api")
class SystemController {
    private final String version;
    private final JdbcTemplate jdbc;

    SystemController(@Value("${training.version}") String version, JdbcTemplate jdbc) {
        this.version = version;
        this.jdbc = jdbc;
    }

    @GetMapping("/health")
    Result<Map<String, String>> health() { return Result.ok(Map.of("status", "UP", "version", version)); }

    @GetMapping("/ready")
    Result<Map<String, String>> ready() {
        try {
            jdbc.queryForObject("SELECT 1", Integer.class);
            return health();
        } catch (DataAccessException error) {
            throw new Api.Failure(HttpStatus.SERVICE_UNAVAILABLE, "NOT_READY", "数据库连接暂不可用");
        }
    }
}

@RestController
@RequestMapping("/api/auth")
class AuthController {
    private final Accounts accounts;
    AuthController(Accounts accounts) { this.accounts = accounts; }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    Result<Profile> register(@Valid @RequestBody Register input) { return Result.ok(accounts.register(input)); }

    @PostMapping("/login")
    Result<Session> login(@Valid @RequestBody Login input) { return Result.ok(accounts.login(input)); }

    @GetMapping("/me")
    Result<Profile> profile(@RequestAttribute(Actor.ATTRIBUTE) Actor actor) { return Result.ok(accounts.profile(actor)); }
}

@RestController
@RequestMapping("/api")
class DirectoryController {
    private final DirectoryService directory;
    DirectoryController(DirectoryService directory) { this.directory = directory; }

    @GetMapping("/users")
    @AllowRoles(Role.ADMIN)
    Result<PageResult<User>> users(@RequestParam(defaultValue = "1") @Min(1) @Max(100000) long page,
                                 @RequestParam(defaultValue = "20") @Min(1) @Max(100) long size,
                                 @RequestParam(required = false) Role role,
                                 @RequestParam(required = false) @Size(max = 100) String keyword) {
        return Result.ok(directory.accounts(page, size, role, keyword));
    }

    @PatchMapping("/users/{id}/status")
    @AllowRoles(Role.ADMIN)
    Result<Void> status(@RequestAttribute(Actor.ATTRIBUTE) Actor actor, @PathVariable long id,
                        @Valid @RequestBody AccountStatus input) {
        directory.setAccountStatus(actor, id, input.enabled());
        return Result.ok(null);
    }

    @GetMapping("/classes")
    Result<PageResult<TrainingClass>> classes(@RequestAttribute(Actor.ATTRIBUTE) Actor actor,
            @RequestParam(defaultValue = "1") @Min(1) @Max(100000) long page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) long size,
            @RequestParam(required = false) @Size(max = 100) String keyword) {
        return Result.ok(directory.classes(actor, page, size, keyword));
    }

    @GetMapping("/classes/{id}")
    Result<TrainingClass> detail(@RequestAttribute(Actor.ATTRIBUTE) Actor actor, @PathVariable long id) {
        return Result.ok(directory.classFor(actor, id));
    }

    @PostMapping("/classes")
    @ResponseStatus(HttpStatus.CREATED)
    @AllowRoles(Role.ADMIN)
    Result<TrainingClass> create(@RequestAttribute(Actor.ATTRIBUTE) Actor actor, @Valid @RequestBody ClassInput input) {
        return Result.ok(directory.saveClass(actor, null, input));
    }

    @PutMapping("/classes/{id}")
    @AllowRoles(Role.ADMIN)
    Result<TrainingClass> edit(@RequestAttribute(Actor.ATTRIBUTE) Actor actor, @PathVariable long id,
                               @Valid @RequestBody ClassInput input) {
        return Result.ok(directory.saveClass(actor, id, input));
    }

    @GetMapping("/classes/{id}/members")
    @AllowRoles({Role.ADMIN, Role.TEACHER})
    Result<List<MemberView>> members(@RequestAttribute(Actor.ATTRIBUTE) Actor actor, @PathVariable long id) {
        return Result.ok(directory.members(actor, id));
    }

    @PostMapping("/classes/{id}/members")
    @ResponseStatus(HttpStatus.CREATED)
    @AllowRoles(Role.ADMIN)
    Result<Void> enroll(@RequestAttribute(Actor.ATTRIBUTE) Actor actor, @PathVariable long id,
                        @Valid @RequestBody MemberInput input) {
        directory.enroll(actor, id, input.studentId());
        return Result.ok(null);
    }
}

@RestController
@RequestMapping("/api/tasks")
class TaskController {
    private final TaskService tasks;
    TaskController(TaskService tasks) { this.tasks = tasks; }

    @GetMapping
    Result<PageResult<Task>> tasks(@RequestAttribute(Actor.ATTRIBUTE) Actor actor,
            @RequestParam(defaultValue = "1") @Min(1) @Max(100000) long page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) long size,
            @RequestParam(required = false) Long classId, @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) @Size(max = 100) String keyword) {
        return Result.ok(tasks.tasks(actor, page, size, classId, status, keyword));
    }

    @GetMapping("/{id}")
    Result<Task> detail(@RequestAttribute(Actor.ATTRIBUTE) Actor actor, @PathVariable long id) {
        return Result.ok(tasks.detail(actor, id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @AllowRoles(Role.TEACHER)
    Result<Task> create(@RequestAttribute(Actor.ATTRIBUTE) Actor actor, @Valid @RequestBody TaskInput input) {
        return Result.ok(tasks.create(actor, input));
    }

    @PutMapping("/{id}")
    @AllowRoles(Role.TEACHER)
    Result<Task> edit(@RequestAttribute(Actor.ATTRIBUTE) Actor actor, @PathVariable long id, @Valid @RequestBody TaskInput input) {
        return Result.ok(tasks.edit(actor, id, input));
    }

    @PostMapping("/{id}/publish")
    @AllowRoles(Role.TEACHER)
    Result<Task> publish(@RequestAttribute(Actor.ATTRIBUTE) Actor actor, @PathVariable long id) {
        return Result.ok(tasks.publish(actor, id));
    }
}

@RestController
@RequestMapping("/api")
class WorkflowController {
    private final WorkflowService workflow;
    WorkflowController(WorkflowService workflow) { this.workflow = workflow; }

    @PostMapping("/tasks/{id}/claims")
    @ResponseStatus(HttpStatus.CREATED)
    @AllowRoles(Role.STUDENT)
    Result<ClaimView> claim(@RequestAttribute(Actor.ATTRIBUTE) Actor actor, @PathVariable long id) {
        return Result.ok(workflow.claim(actor, id));
    }

    @GetMapping("/claims/mine")
    @AllowRoles(Role.STUDENT)
    Result<PageResult<ClaimView>> mine(@RequestAttribute(Actor.ATTRIBUTE) Actor actor,
            @RequestParam(defaultValue = "1") @Min(1) @Max(100000) long page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) long size, @RequestParam(required = false) Status status,
            @RequestParam(required = false) @Size(max = 100) String keyword, @RequestParam(required = false) Boolean late) {
        return Result.ok(workflow.mine(actor, page, size, status, keyword, late));
    }

    @GetMapping("/claims/queue")
    @AllowRoles({Role.TEACHER, Role.ADMIN})
    Result<PageResult<ClaimView>> queue(@RequestAttribute(Actor.ATTRIBUTE) Actor actor,
            @RequestParam(defaultValue = "1") @Min(1) @Max(100000) long page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) long size, @RequestParam(required = false) Status status,
            @RequestParam(required = false) @Size(max = 100) String keyword, @RequestParam(required = false) Boolean late) {
        return Result.ok(workflow.queue(actor, page, size, status, keyword, late));
    }

    @GetMapping("/claims/{id}")
    Result<ClaimView> detail(@RequestAttribute(Actor.ATTRIBUTE) Actor actor, @PathVariable long id) {
        return Result.ok(workflow.detail(actor, id));
    }

    @GetMapping("/claims/{id}/history")
    Result<History> history(@RequestAttribute(Actor.ATTRIBUTE) Actor actor, @PathVariable long id) {
        return Result.ok(workflow.history(actor, id));
    }

    @PostMapping("/claims/{id}/submissions")
    @AllowRoles(Role.STUDENT)
    Result<ClaimView> submit(@RequestAttribute(Actor.ATTRIBUTE) Actor actor, @PathVariable long id,
                             @Valid @RequestBody SubmissionInput input) {
        return Result.ok(workflow.submit(actor, id, input));
    }

    @PostMapping("/claims/{id}/review/start")
    @AllowRoles(Role.TEACHER)
    Result<ClaimView> start(@RequestAttribute(Actor.ATTRIBUTE) Actor actor, @PathVariable long id) {
        return Result.ok(workflow.startReview(actor, id));
    }

    @PostMapping("/claims/{id}/review/return")
    @AllowRoles(Role.TEACHER)
    Result<ClaimView> returnForWork(@RequestAttribute(Actor.ATTRIBUTE) Actor actor, @PathVariable long id,
                                    @Valid @RequestBody ReturnInput input) {
        return Result.ok(workflow.returnForWork(actor, id, input));
    }

    @PostMapping("/claims/{id}/review/score")
    @AllowRoles(Role.TEACHER)
    Result<ClaimView> score(@RequestAttribute(Actor.ATTRIBUTE) Actor actor, @PathVariable long id,
                            @Valid @RequestBody ScoreInput input) {
        return Result.ok(workflow.score(actor, id, input));
    }

    @PostMapping("/claims/{id}/archive")
    @AllowRoles(Role.TEACHER)
    Result<ClaimView> archive(@RequestAttribute(Actor.ATTRIBUTE) Actor actor, @PathVariable long id) {
        return Result.ok(workflow.archive(actor, id));
    }

    @GetMapping("/stats/submissions")
    @AllowRoles({Role.TEACHER, Role.ADMIN})
    Result<List<SubmissionMetric>> submissions(@RequestAttribute(Actor.ATTRIBUTE) Actor actor) {
        return Result.ok(workflow.submissionMetrics(actor));
    }

    @GetMapping("/stats/scores")
    @AllowRoles({Role.TEACHER, Role.ADMIN})
    Result<List<ScoreMetric>> scores(@RequestAttribute(Actor.ATTRIBUTE) Actor actor) {
        return Result.ok(workflow.scoreMetrics(actor));
    }
}
