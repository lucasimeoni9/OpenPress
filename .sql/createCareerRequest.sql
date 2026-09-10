CREATE TABLE career_request (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    body TEXT NOT NULL,
    user_id BIGINT NOT NULL,
    FOREIGN KEY (user_id) REFERENCES users(id),
    role_id BIGINT NOT NULL,
    FOREIGN KEY (role_id) REFERENCES roles(id),
    is_checked BOOLEAN NOT NULL DEFAULT FALSE
);