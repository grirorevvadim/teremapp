create table users
(
    id            bigserial primary key,
    full_name     varchar(100) not null,
    email         varchar(100) not null unique,
    password_hash varchar(100) not null,
    role          varchar(20)  not null check (role in ('USER', 'MANAGER'))
);

create table houses
(
    id         bigserial primary key,
    address    varchar(200) not null,
    manager_id bigint       not null references users (id)
);

create table apartments
(
    id       bigserial primary key,
    number   int    not null,
    owner_id bigint not null references users (id),
    house_id bigint not null references houses (id) on delete cascade,
    unique (house_id, number)
);

create table providers
(
    id    bigserial primary key,
    name  varchar(100) not null,
    phone varchar(50),
    email varchar(100)
);

create table connections
(
    id           bigserial primary key,
    house_id     bigint references houses (id) on delete cascade,
    apartment_id bigint references apartments (id) on delete cascade,
    service_name varchar(100) not null,
    provider_id  bigint       not null references providers (id) on delete restrict,
    check ((house_id is null) <> (apartment_id is null))
);

create index connections_house_idx on connections (house_id);
create index connections_apartment_idx on connections (apartment_id);

create unique index connections_house_service_uq on connections (house_id, service_name) where house_id is not null;
create unique index connections_apartment_service_uq on connections (apartment_id, service_name) where apartment_id is not null;