package campus.training;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import static campus.training.Contracts.*;
import static campus.training.Model.*;

@Service
class DirectoryService {
    private static final Logger log = LoggerFactory.getLogger(DirectoryService.class);

    private final Users users;
    private final Classes classes;
    private final Members members;

    DirectoryService(Users users, Classes classes, Members members) {
        this.users = users;
        this.classes = classes;
        this.members = members;
    }

    PageResult<User> accounts(long page, long size, Role role, String keyword) {
        return PageResult.from(users.selectPage(new Page<>(page, size), new QueryWrapper<User>()
                .select("id", "username", "display_name", "role", "enabled")
                .eq(role != null, "role", role)
                .and(hasText(keyword), query -> query.like("username", keyword).or().like("display_name", keyword))
                .orderByAsc("id")));
    }

    void setAccountStatus(Actor actor, long id, boolean enabled) {
        if (actor.id() == id) throw Api.conflict("不能修改当前登录账号的启用状态");
        if (users.update(null, new UpdateWrapper<User>().eq("id", id).set("enabled", enabled)) == 0) {
            throw Api.missing("账号");
        }
        log.info("account status changed operator={} targetId={} enabled={}", actor.id(), id, enabled);
    }

    PageResult<TrainingClass> classes(Actor actor, long page, long size, String keyword) {
        var query = new QueryWrapper<TrainingClass>().like(hasText(keyword), "name", keyword).orderByAsc("id");
        if (actor.role() == Role.TEACHER) query.eq("teacher_id", actor.id());
        if (actor.role() == Role.STUDENT) {
            query.apply("EXISTS (SELECT 1 FROM class_members m WHERE m.class_id=training_classes.id AND m.student_id={0})", actor.id());
        }
        return PageResult.from(classes.selectPage(new Page<>(page, size), query));
    }

    TrainingClass classFor(Actor actor, long id) {
        var item = classes.selectById(id);
        if (item == null) throw Api.missing("班级");
        if (actor.role() == Role.TEACHER && !Objects.equals(item.teacherId, actor.id())) {
            log.warn("class access denied actor={} role={} classId={} reason=not_owner", actor.id(), actor.role(), id);
            throw Api.forbidden();
        }
        if (actor.role() == Role.STUDENT && !isMember(id, actor.id())) {
            log.warn("class access denied actor={} role={} classId={} reason=not_member", actor.id(), actor.role(), id);
            throw Api.forbidden();
        }
        return item;
    }

    boolean isMember(long classId, long studentId) {
        return members.exists(new QueryWrapper<ClassMember>().eq("class_id", classId).eq("student_id", studentId));
    }

    TrainingClass saveClass(Actor actor, Long id, ClassInput input) {
        requireUser(input.teacherId(), Role.TEACHER);
        var item = id == null ? new TrainingClass() : classFor(actor, id);
        var name = input.name().strip();
        if (classes.exists(new QueryWrapper<TrainingClass>().eq("name", name).ne(id != null, "id", id))) {
            throw Api.conflict("班级名称已存在，请换一个名称");
        }
        item.name = name;
        item.teacherId = input.teacherId();
        if (id == null) classes.insert(item);
        else classes.updateById(item);
        log.info("class saved operator={} classId={} teacherId={} created={}", actor.id(), item.id, item.teacherId, id == null);
        return item;
    }

    List<MemberView> members(Actor actor, long id) {
        classFor(actor, id);
        return members.members(id);
    }

    void enroll(Actor actor, long id, long studentId) {
        classFor(actor, id);
        requireUser(studentId, Role.STUDENT);
        if (members.exists(new QueryWrapper<ClassMember>().eq("class_id", id).eq("student_id", studentId))) {
            throw Api.conflict("该学生已在此班级中");
        }
        var member = new ClassMember();
        member.classId = id;
        member.studentId = studentId;
        members.insert(member);
        log.info("class member enrolled operator={} classId={} studentId={}", actor.id(), id, studentId);
    }

    private void requireUser(long id, Role role) {
        var user = users.selectById(id);
        if (user == null || !user.enabled || user.role != role) throw Api.invalid("指定账号不存在、已停用或角色不符");
    }

    private static boolean hasText(String value) { return value != null && !value.isBlank(); }
}
