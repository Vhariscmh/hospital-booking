INSERT IGNORE INTO users (name, email, password_hash, role)
VALUES (
  'Robot Test Admin',
  'admin@test.com',
  '$2b$10$3l/FHtfmSeIy.g26vZgijeJEqDPXwxJa6aWmfn.W1yhR3F8BAosii',
  'ADMIN'
);
