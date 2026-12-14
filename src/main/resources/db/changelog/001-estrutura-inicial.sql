--liquibase formatted sql

--changeset guilherme:001-estrutura-inicial
create table pedido (
    id            uuid primary key,
    cliente       varchar(120)   not null,
    valor_total   numeric(12, 2) not null,
    status        varchar(30)    not null,
    criado_em     timestamptz    not null,
    atualizado_em timestamptz    not null,
    versao        bigint         not null
);

create table status_historico (
    id            bigserial primary key,
    pedido_id     uuid        not null references pedido (id),
    status        varchar(30) not null,
    evento_id     uuid        not null,
    registrado_em timestamptz not null
);
create index ix_status_historico_pedido on status_historico (pedido_id);

create table outbox_evento (
    id           uuid primary key,
    agregado_id  uuid         not null,
    topico       varchar(120) not null,
    payload      text         not null,
    criado_em    timestamptz  not null,
    publicado_em timestamptz
);
create index ix_outbox_pendente on outbox_evento (criado_em) where publicado_em is null;

create table evento_processado (
    evento_id     uuid primary key,
    processado_em timestamptz not null
);
