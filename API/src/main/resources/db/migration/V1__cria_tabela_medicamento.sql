-- Medicamentos registrados na ANVISA.
-- Migrations são IMUTÁVEIS depois de aplicadas em qualquer ambiente compartilhado:
-- para mudar o esquema, crie uma nova versão (V2__..., V3__...).

create table medicamento (
    id              uuid                     not null,
    numero_registro varchar(13)              not null,
    nome_produto    varchar(255)             not null,
    razao_social    varchar(255)             not null,
    cnpj            varchar(14)              not null,
    criado_em       timestamp with time zone not null,
    versao          bigint                   not null,

    constraint pk_medicamento primary key (id),
    constraint uk_medicamento_numero_registro unique (numero_registro),
    -- Defesa em profundidade: o banco também recusa formatos inválidos.
    constraint ck_medicamento_numero_registro check (numero_registro ~ '^([0-9]{9}|[0-9]{13})$'),
    constraint ck_medicamento_cnpj check (cnpj ~ '^[0-9A-Z]{12}[0-9]{2}$')
);
