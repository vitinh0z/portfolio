-- Placar do CTF. Separado das metas: o CTF não lê nem escreve nada fora daqui.
create table ctf_player (
    id         uuid primary key,
    nickname   varchar(20) not null unique,
    token_hash varchar(64) not null unique,
    created_at timestamptz not null
);

create table ctf_solve (
    player_id uuid        not null references ctf_player (id) on delete cascade,
    challenge int         not null,
    solved_at timestamptz not null,
    primary key (player_id, challenge)
);

create table ctf_hint (
    player_id uuid not null references ctf_player (id) on delete cascade,
    challenge int  not null,
    primary key (player_id, challenge)
);
