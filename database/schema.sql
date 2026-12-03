SET NAMES utf8mb4;

CREATE TABLE users (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(24) NOT NULL UNIQUE,
  display_name VARCHAR(40) NOT NULL,
  password_hash VARCHAR(60),
  role ENUM('ADMIN','TEACHER','STUDENT') NOT NULL,
  enabled BOOLEAN NOT NULL DEFAULT TRUE,
  INDEX ix_users_role (role, enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE training_classes (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(80) NOT NULL UNIQUE,
  teacher_id BIGINT NOT NULL,
  FOREIGN KEY (teacher_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE class_members (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  class_id BIGINT NOT NULL,
  student_id BIGINT NOT NULL,
  UNIQUE KEY uq_class_student (class_id, student_id),
  FOREIGN KEY (class_id) REFERENCES training_classes(id),
  FOREIGN KEY (student_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE training_tasks (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  class_id BIGINT NOT NULL,
  created_by BIGINT NOT NULL,
  title VARCHAR(120) NOT NULL,
  description TEXT NOT NULL,
  deadline DATETIME(6) NOT NULL,
  published_at DATETIME(6),
  status ENUM('DRAFT','PUBLISHED') NOT NULL DEFAULT 'DRAFT',
  version INT NOT NULL DEFAULT 0,
  INDEX ix_task_state (class_id, status, deadline),
  FOREIGN KEY (class_id) REFERENCES training_classes(id),
  FOREIGN KEY (created_by) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE task_claims (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  task_id BIGINT NOT NULL,
  student_id BIGINT NOT NULL,
  status ENUM('CLAIMED','SUBMITTED','IN_REVIEW','RETURNED','REVIEWED','ARCHIVED') NOT NULL,
  attempt INT NOT NULL DEFAULT 0,
  final_score INT,
  version INT NOT NULL DEFAULT 0,
  claimed_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  UNIQUE KEY uq_task_student (task_id, student_id),
  INDEX ix_claim_queue (status, updated_at, id),
  INDEX ix_student_claims (student_id, updated_at, id),
  CHECK (final_score BETWEEN 0 AND 100),
  FOREIGN KEY (task_id) REFERENCES training_tasks(id),
  FOREIGN KEY (student_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE submissions (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  claim_id BIGINT NOT NULL,
  attempt INT NOT NULL,
  content TEXT NOT NULL,
  resource_url VARCHAR(512),
  late BOOLEAN NOT NULL,
  submitted_at DATETIME(6) NOT NULL,
  UNIQUE KEY uq_claim_attempt (claim_id, attempt),
  FOREIGN KEY (claim_id) REFERENCES task_claims(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE task_reviews (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  submission_id BIGINT NOT NULL UNIQUE,
  teacher_id BIGINT NOT NULL,
  decision ENUM('RETURN','SCORE') NOT NULL,
  score INT,
  feedback VARCHAR(500) NOT NULL,
  reviewed_at DATETIME(6) NOT NULL,
  CHECK ((decision='RETURN' AND score IS NULL) OR (decision='SCORE' AND score IS NOT NULL AND score BETWEEN 0 AND 100)),
  FOREIGN KEY (submission_id) REFERENCES submissions(id),
  FOREIGN KEY (teacher_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE status_logs (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  claim_id BIGINT NOT NULL,
  actor_id BIGINT NOT NULL,
  from_status ENUM('CLAIMED','SUBMITTED','IN_REVIEW','RETURNED','REVIEWED','ARCHIVED'),
  to_status ENUM('CLAIMED','SUBMITTED','IN_REVIEW','RETURNED','REVIEWED','ARCHIVED') NOT NULL,
  note VARCHAR(500) NOT NULL,
  changed_at DATETIME(6) NOT NULL,
  INDEX ix_claim_history (claim_id, id),
  FOREIGN KEY (claim_id) REFERENCES task_claims(id),
  FOREIGN KEY (actor_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
