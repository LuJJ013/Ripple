CREATE TABLE IF NOT EXISTS `user` (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    create_time DATETIME
) CHARACTER SET utf8mb4;

CREATE TABLE IF NOT EXISTS conversation (
    id CHAR(36) PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(120) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    updated_at DATETIME(6) NOT NULL,
    INDEX (user_id, updated_at),
    FOREIGN KEY (user_id) REFERENCES `user`(id) ON DELETE CASCADE
) CHARACTER SET utf8mb4;

CREATE TABLE IF NOT EXISTS message (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    conversation_id CHAR(36) NOT NULL,
    role_name VARCHAR(16) NOT NULL,
    content MEDIUMTEXT NOT NULL,
    INDEX (conversation_id, id),
    FOREIGN KEY (conversation_id) REFERENCES conversation(id) ON DELETE CASCADE
) CHARACTER SET utf8mb4;
