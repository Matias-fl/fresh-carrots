-- Reseñas y estadísticas de una película sin recorrer toda la tabla (antes solo lo creaba el seeder).
create index if not exists idx_resenas_pelicula_fecha_id on resenas (pelicula_id, fecha_resena desc, id desc);
drop index if exists idx_resenas_pelicula_usuario;
-- idx_resenas_usuario_fecha_id ya empieza por usuario_id.
drop index if exists idx_resenas_usuario;
