create table goal (
    id          uuid primary key,
    slug        varchar(80)   not null unique,
    title       varchar(120)  not null,
    description varchar(2000) not null,
    status      varchar(20)   not null,
    due_date    date,
    final_note  varchar(1000),
    created_at  timestamptz   not null
);

create table step (
    id       uuid primary key,
    goal_id  uuid         not null references goal (id) on delete cascade,
    text     varchar(200) not null,
    position int          not null,
    done_at  timestamptz
);
create index step_goal on step (goal_id);

create table check_in (
    id         uuid primary key,
    goal_id    uuid         not null references goal (id) on delete cascade,
    text       varchar(500) not null,
    created_at timestamptz  not null
);
create index check_in_goal on check_in (goal_id, created_at desc);

-- Quem segue uma meta. Descadastrar apaga a linha.
create table follower (
    id                   uuid primary key,
    goal_id              uuid         not null references goal (id) on delete cascade,
    email                varchar(254) not null,
    confirm_token_hash   varchar(64),
    confirmation_sent_at timestamptz  not null,
    confirmed_at         timestamptz,
    unique (goal_id, email)
);
create index follower_token on follower (confirm_token_hash);

-- Uma cobrança por IP, por meta, por dia: o unique garante mesmo com cliques simultâneos.
create table nudge (
    id         uuid primary key,
    goal_id    uuid        not null references goal (id) on delete cascade,
    ip_hash    varchar(64) not null,
    day        date        not null,
    created_at timestamptz not null,
    unique (goal_id, ip_hash, day)
);
