insert into users (full_name, email, password_hash, role)
values ('Ольга Арендатор', 'tenant@demo.com', crypt('demo123', gen_salt('bf', 10)), 'USER');