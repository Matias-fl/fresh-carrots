-- Sube al cambiar la contraseña e invalida los JWT emitidos antes. IF NOT EXISTS: ddl-auto=update pudo haberla creado.
alter table usuario add column if not exists version_credenciales integer default 0 not null;
