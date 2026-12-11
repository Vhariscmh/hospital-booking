INSERT IGNORE INTO specializations (name)
VALUES ('Cardiology');

INSERT INTO users (name, email, password_hash, role)
VALUES (
  'Robot Test Admin',
  'admin@test.com',
  '$2b$10$.VGYpL24boRjf7jphBYoVOKYT4N6SV8Haj0.1C7oiBgX6R19Yf3c6',
  'ADMIN'
)
ON DUPLICATE KEY UPDATE
  name = 'Robot Test Admin',
  password_hash = '$2b$10$.VGYpL24boRjf7jphBYoVOKYT4N6SV8Haj0.1C7oiBgX6R19Yf3c6',
  role = 'ADMIN';
