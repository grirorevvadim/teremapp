create table apartment_access
(
    id           bigserial primary key,
    apartment_id bigint      not null references apartments (id) on delete cascade,
    user_id      bigint      not null references users (id),
    granted_by   bigint      not null references users (id),
    granted_at   timestamptz not null default now(),
    expires_at   timestamptz,
    unique (apartment_id, user_id)
);

create index apartment_access_user_idx on apartment_access (user_id);