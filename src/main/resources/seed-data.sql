INSERT INTO event_category (name)
VALUES ('Technology'),
       ('Education'),
       ('Business');

INSERT INTO participant (full_name, email, phone)
VALUES ('Arta Krasniqi', 'arta@example.com', '+38970111222'),
       ('Blerim Ademi', 'blerim@example.com', '+38970333444');

INSERT INTO `event` (title, description, category_id, event_date, capacity, status)
VALUES ('Java Backend Workshop', 'JAX-RS, JDBC, MySQL and layered architecture.', 1, '2026-08-15 10:00:00', 40, 'ACTIVE'),
       ('Startup Networking Night', 'Business networking event for founders.', 3, '2026-09-10 18:00:00', 80, 'ACTIVE');

INSERT INTO event_registration (event_id, participant_id, status)
VALUES (1, 1, 'REGISTERED');
