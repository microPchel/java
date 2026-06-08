INSERT INTO users(email, password, role)
VALUES
    ('admin@example.com', '{noop}password', 'ADMIN'),
    ('user@example.com', '{noop}password', 'USER')
ON CONFLICT (email) DO UPDATE SET
    password = EXCLUDED.password,
    role = EXCLUDED.role;

INSERT INTO rooms(name, description, capacity, location, status)
VALUES
    ('A-101', 'Small meeting room with whiteboard', 8, 'Building A, floor 1', 'AVAILABLE'),
    ('B-205', 'Lecture room', 40, 'Building B, floor 2', 'AVAILABLE'),
    ('C-310', 'Computer class', 25, 'Building C, floor 3', 'MAINTENANCE')
ON CONFLICT (name) DO UPDATE SET
    description = EXCLUDED.description,
    capacity = EXCLUDED.capacity,
    location = EXCLUDED.location,
    status = EXCLUDED.status;

INSERT INTO equipment(name, description)
VALUES
    ('Projector', 'Full HD projector'),
    ('Whiteboard', 'Marker board'),
    ('Microphone', 'Wireless microphone')
ON CONFLICT (name) DO UPDATE SET
    description = EXCLUDED.description;

INSERT INTO room_schedules(room_id, day_of_week, available_from, available_to)
SELECT r.id, v.day_of_week, v.available_from::time, v.available_to::time
FROM (VALUES
    ('A-101', 'MONDAY', '08:00', '20:00'),
    ('A-101', 'TUESDAY', '08:00', '20:00'),
    ('B-205', 'MONDAY', '09:00', '18:00')
) AS v(room_name, day_of_week, available_from, available_to)
JOIN rooms r ON r.name = v.room_name
ON CONFLICT (room_id, day_of_week) DO UPDATE SET
    available_from = EXCLUDED.available_from,
    available_to = EXCLUDED.available_to;
