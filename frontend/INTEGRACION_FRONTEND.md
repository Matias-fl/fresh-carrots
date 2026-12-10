# Cambios de frontend: filtros y edición de reseñas

## Búsqueda y filtros
El panel de filtros comienza cerrado y se despliega desde el botón **Filtrar**. Si hay filtros activos, el botón lo indica; los controles conservan el diseño original al abrirse.
La página principal consulta los catálogos de `GET /api/peliculas/generos` y `GET /api/peliculas/plataformas`. Al aplicar los filtros envía `GET /api/peliculas/buscar` con `query`, `page`, `anio` y parámetros repetidos `generos` y `plataformas` (por ejemplo, `generos=18&generos=35`). Los filtros pueden combinarse.

## Edición de reseñas
La interfaz reutiliza `PUT /api/reviews/{id}` y envía el DTO de edición con `peliculaId`, `tituloPelicula`, `anioPelicula`, `calificacion`, `texto` y, si está disponible, `fecha`. El botón en el diario aparece para la reseña del usuario autenticado; en el detalle de película aparece únicamente cuando el nombre de usuario de la reseña coincide con el usuario autenticado.

**Pendiente de backend confirmado en el ZIP recibido:** `ResenaController` incluye `GET /{id}` y `DELETE /{id}`, pero no incluye un método `@PutMapping("/{id}")`. Para que guardar cambios funcione, el backend debe implementar ese endpoint, autenticar al usuario desde el token y verificar que la reseña pertenezca a ese usuario antes de actualizarla. El frontend ya maneja el error de ese caso sin simular un guardado exitoso.

## Archivos principales
- `src/pages/HomePage.jsx`: controles, estado y aplicación de filtros.
- `src/api/moviesApi.js`: consulta de géneros, plataformas y búsqueda con parámetros de filtro.
- `src/components/reviews/ReviewEditDialog.jsx`: diálogo reutilizable de edición con estrellas, texto, validación y estados de guardado.
- `src/pages/DiaryPage.jsx`: edición desde el diario y actualización de la lista tras guardar. Define `handleReviewUpdated`, que era necesario para evitar el error `handleReviewUpdated is not defined` y permitir que cargue el diario.
- `src/components/reviews/ReviewCard.jsx`: diálogo de edición y actualización de cada reseña.
- `src/pages/MovieDetailPage.jsx`: botón de edición limitado a la reseña propia y actualización local de la reseña.
- `src/styles/HomePage.module.css`, `src/styles/ReviewCard.module.css`, `src/styles/MovieDetailPage.module.css` y `src/styles/ReviewEditDialog.module.css`: estilos coherentes con el tema existente.
