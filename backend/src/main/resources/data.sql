INSERT INTO users (login, full_name, email, password, role)
VALUES ('admin', 'Администратор', 'admin@example.com', '<bcrypt-хэш>', 'ADMIN')
    ON CONFLICT (login) DO NOTHING;