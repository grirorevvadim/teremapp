create extension if not exists pgcrypto;

-- пароль у всех демо-пользователей: demo123
insert into users (full_name, email, password_hash, role)
values ('Иван Управдомов', 'manager@demo.com', crypt('demo123', gen_salt('bf', 10)), 'MANAGER'),
       ('Анна Владелец',   'owner1@demo.com',  crypt('demo123', gen_salt('bf', 10)), 'USER'),
       ('Пётр Сосед',      'owner2@demo.com',  crypt('demo123', gen_salt('bf', 10)), 'USER');

insert into houses (address, manager_id)
select 'ул. Демонстрационная, 1', id from users where email = 'manager@demo.com';

insert into apartments (number, owner_id, house_id)
select 1, u.id, h.id
from users u, houses h
where u.email = 'owner1@demo.com' and h.address = 'ул. Демонстрационная, 1';

insert into apartments (number, owner_id, house_id)
select 2, u.id, h.id
from users u, houses h
where u.email = 'owner2@demo.com' and h.address = 'ул. Демонстрационная, 1';

insert into providers (provider_name, provider_phone, provider_email)
values ('Водоканал',    '+7 000 000-00-01', 'info@vodokanal.example'),
       ('Теплосеть',    '+7 000 000-00-02', 'info@teplo.example'),
       ('Интернет-Плюс','+7 000 000-00-03', 'help@inet.example');

-- домовые подключения
insert into connections (house_id, service_name, provider_id)
select h.id, s.service, p.id
from houses h
         join (values ('Холодная вода', 'Водоканал'),
                      ('Отопление',     'Теплосеть')) as s(service, provider) on true
         join providers p on p.provider_name = s.provider;

-- квартирные подключения
insert into connections (apartment_id, service_name, provider_id)
select a.id, 'Интернет', p.id
from apartments a, providers p
where a.number = 1 and p.provider_name = 'Интернет-Плюс';

insert into connections (apartment_id, service_name, provider_id)
select a.id, 'Интернет', p.id
from apartments a, providers p
where a.number = 2 and p.provider_name = 'Интернет-Плюс';