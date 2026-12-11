#!/usr/bin/env python3
"""Verify a running T53 deployment and print a credential-free test transcript."""
import argparse
import json
import os
import uuid
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timedelta, timezone
from urllib.error import HTTPError
from urllib.request import Request, urlopen


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("base_url", help="Frontend origin, for example http://127.0.0.1:18090")
    args = parser.parse_args()
    password = os.environ["DEMO_PASSWORD"]
    base = args.base_url.rstrip("/") + "/api"
    suffix = uuid.uuid4().hex[:8]

    def request(method, path, expected=200, token=None, payload=None):
        headers = {"Accept": "application/json"}
        if token:
            headers["Authorization"] = "Bearer " + token
        data = None
        if payload is not None:
            headers["Content-Type"] = "application/json"
            data = json.dumps(payload, ensure_ascii=False).encode()
        req = Request(base + path, data=data, method=method, headers=headers)
        try:
            with urlopen(req, timeout=30) as response:
                status, body = response.status, response.read()
        except HTTPError as error:
            status, body = error.code, error.read()
        allowed = expected if isinstance(expected, tuple) else (expected,)
        if status not in allowed:
            try:
                message = json.loads(body).get("code")
            except (ValueError, AttributeError):
                message = "non-JSON response"
            raise AssertionError(f"{method} {path}: expected {allowed}, got {status} ({message})")
        return status, json.loads(body).get("data")

    def login(username):
        return request("POST", "/auth/login", payload={"username": username, "password": password})[1]["token"]

    def call(method, path, token=None, payload=None, expected=200):
        return request(method, path, expected, token, payload)[1]

    print("验证时间", datetime.now().astimezone().isoformat(timespec="seconds"), flush=True)
    print("入口", args.base_url, flush=True)
    print("健康与就绪", call("GET", "/ready"), flush=True)
    call("GET", "/tasks", expected=401)
    admin, teacher, other_teacher, student, other_student = map(
        login, ("admin", "teacher01", "teacher02", "student01", "student02")
    )

    student_username = "verify_" + suffix
    profile = call("POST", "/auth/register", payload={
        "username": student_username, "displayName": "验收学员 " + suffix, "password": password,
    }, expected=201)
    assert profile["role"] == "STUDENT"
    call("POST", "/classes/1/members", admin, {"studentId": profile["id"]}, 201)
    late_student = login(student_username)
    print("通过 登录、学生注册、管理员加入班级和未登录拦截", flush=True)

    deadline = (datetime.now(timezone.utc) + timedelta(hours=4)).replace(tzinfo=None, microsecond=0).isoformat()
    task = call("POST", "/tasks", teacher, {
        "classId": 1, "title": "端到端验收 " + suffix, "description": "完整状态、异常与权限验证",
        "deadline": deadline,
    }, 201)
    path = f"/tasks/{task['id']}"
    assert task["status"] == "DRAFT"
    call("GET", path, student, expected=404)
    assert call("POST", path + "/publish", teacher)["status"] == "PUBLISHED"
    assert call("GET", "/tasks?classId=1&keyword=" + suffix, student)["total"] == 1

    with ThreadPoolExecutor(max_workers=2) as pool:
        replies = list(pool.map(lambda _: request("POST", path + "/claims", (201, 409), student), range(2)))
    assert sorted(code for code, _ in replies) == [201, 409]
    claim = next(data for code, data in replies if code == 201)
    item = f"/claims/{claim['id']}"
    assert claim["status"] == "CLAIMED"
    call("GET", item, other_student, expected=403)
    call("GET", item + "/history", other_student, expected=403)
    call("POST", item + "/submissions", other_student, {"content": "访问验证"}, 403)
    call("POST", item + "/review/start", other_teacher, expected=403)
    call("POST", item + "/review/score", student, {"score": 99, "feedback": "角色验证"}, 403)
    call("POST", item + "/archive", teacher, expected=409)
    assert call("GET", "/claims/queue?keyword=" + suffix + "&status=CLAIMED", teacher)["total"] == 1
    print("通过 并发领取 201/409、水平及角色越权 403、非法流转 409、条件分页和关联查询", flush=True)

    assert call("POST", item + "/submissions", student, {"content": "第一版验证成果"})["status"] == "SUBMITTED"
    assert call("POST", item + "/review/start", teacher)["status"] == "IN_REVIEW"
    assert call("POST", item + "/review/return", teacher, {"feedback": "补充验收结果"})["status"] == "RETURNED"
    retry = call("POST", item + "/submissions", student, {"content": "第二版验证成果"})
    assert retry["status"] == "SUBMITTED" and retry["attempt"] == 2 and not retry["late"]
    assert call("POST", item + "/review/start", teacher)["status"] == "IN_REVIEW"
    call("POST", item + "/review/score", teacher, {"score": 123, "feedback": "输入范围测试"}, 400)
    graded = call("POST", item + "/review/score", teacher, {"score": 93, "feedback": "验收完整"})
    assert graded["status"] == "REVIEWED" and graded["finalScore"] == 93
    assert call("POST", item + "/archive", teacher)["status"] == "ARCHIVED"
    history = call("GET", item + "/history", student)
    assert len(history["submissions"]) == 2 and len(history["reviews"]) == 2 and len(history["logs"]) == 8
    print(f"通过 退回重交后评分归档，领取单 {claim['id']} 保留 2 版成果、2 次评审、8 条流转日志", flush=True)

    late_claim = call("POST", "/tasks/2/claims", late_student, expected=201)
    late_id = late_claim["id"]
    late_reply = call("POST", f"/claims/{late_id}/submissions", late_student, {"content": "使用已截止的种子任务"})
    assert late_reply["late"] and late_reply["status"] == "SUBMITTED"
    assert any(row["id"] == late_id for row in call("GET", "/claims/mine?late=true", late_student)["items"])
    print(f"通过 逾期提交和筛选，领取单 {late_id}", flush=True)

    submission = next(row for row in call("GET", "/stats/submissions", teacher) if row["taskId"] == task["id"])
    score = next(row for row in call("GET", "/stats/scores", teacher) if row["taskId"] == task["id"])
    assert (submission["claimCount"], submission["submittedCount"], submission["rate"]) == (1, 1, 100)
    assert (score["scoredCount"], score["averageScore"]) == (1, 93)
    print("通过 统计提交率 100%，重交未重复计数，平均分 93", flush=True)

    assert call("GET", "/users?page=1&size=10&role=STUDENT", admin)["total"] >= 1
    call("PATCH", f"/users/{profile['id']}/status", admin, {"enabled": False})
    call("PATCH", f"/users/{profile['id']}/status", admin, {"enabled": True})
    call("PATCH", f"/users/{profile['id']}/status", student, {"enabled": False}, 403)
    classes = call("GET", "/classes?page=1&size=10", admin)
    assert classes["total"] >= 1
    members = call("GET", "/classes/1/members", admin)
    assert any(row["id"] == profile["id"] for row in members)
    assert call("GET", "/claims/queue?status=ARCHIVED&page=1&size=10", teacher)["total"] >= 1
    print("通过 管理类接口：用户分页、启停账号、班级列表与成员、评审队列", flush=True)
    print(f"测试标识 {suffix}，任务 {task['id']}，全部断言通过", flush=True)


if __name__ == "__main__":
    main()
