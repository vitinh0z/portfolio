-- O hash do IP só serve para o limite de uma cobrança por dia. Passado o dia,
-- ele é apagado (vira null), então a coluna precisa aceitar null.
alter table nudge alter column ip_hash drop not null;
