INSERT INTO users (username, email, password)
VALUES (
        'admin',
        'admin@aulab.it',
        '$2a$10$oMiUOq5ToRfUI/Zprg5nE.qt8nT9KKJZoDBu1SIWuj.UGx8aRHwxS'
    );
INSERT INTO roles (name)
VALUES ('ROLE_ADMIN'),
    ('ROLE_REVISOR'),
    ('ROLE_WRITER'),
    ('ROLE_USER');
INSERT INTO users_roles (user_id, role_id)
SELECT users.id,
    roles.id
FROM users
    CROSS JOIN roles
WHERE users.email = 'admin@aulab.it'
    AND roles.name = 'ROLE_ADMIN';
INSERT INTO categories (name)
VALUES ('politica'),
    ('economia'),
    ('food&drink'),
    ('sport'),
    ('intrattenimento'),
    ('tech');