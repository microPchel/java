INSERT INTO users(email, password, role) VALUES
('admin@example.com', '$2a$10$P5tU2fyV4KH/.EfHfNFnOOwBq8N3M45o1JYY0lskvU3HDYPm8LLSq', 'ADMIN'),
('user@example.com', '$2a$10$P5tU2fyV4KH/.EfHfNFnOOwBq8N3M45o1JYY0lskvU3HDYPm8LLSq', 'USER');
INSERT INTO rooms(name, description, capacity, location, status) VALUES
('A-101', 'Small meeting room with whiteboard', 8, 'Building A, floor 1', 'AVAILABLE'),
('B-205', 'Lecture room', 40, 'Building B, floor 2', 'AVAILABLE'),
('C-310', 'Computer class', 25, 'Building C, floor 3', 'MAINTENANCE');
INSERT INTO equipment(name, description) VALUES
('Projector', 'Full HD projector'), ('Whiteboard', 'Marker board'), ('Microphone', 'Wireless microphone');
INSERT INTO room_schedules(room_id, day_of_week, available_from, available_to) VALUES
(1, 'MONDAY', '08:00', '20:00'), (1, 'TUESDAY', '08:00', '20:00'), (2, 'MONDAY', '09:00', '18:00');
