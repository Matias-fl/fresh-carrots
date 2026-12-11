# Fresh Carrots

**Tu diario personal de cine.** Descubrí películas, registrá lo que viste y compartí tus reseñas con la comunidad.

Fresh Carrots es una aplicación web inspirada en Letterboxd, desarrollada como proyecto académico para la materia Elementos de Ingeniería de Software de la Universidad Nacional de Quilmes (UNQ).


## Funcionalidades

- Buscá películas por título y explorá tendencias.
- Filtrá el catálogo por año, género y plataformas de streaming.
- Consultá fichas con sinopsis, elenco, tráiler y disponibilidad en Argentina.
- Registrate, iniciá sesión y recuperá el acceso a tu cuenta.
- Puntúa películas, escribí reseñas y marcá spoilers.
- Guardá múltiples visionados y consultá tu diario y estadísticas personales.
- Explorá perfiles públicos y marcá reseñas con “me gusta”.

El catálogo y los datos de películas se consultan a través de la API de [TMDB](https://www.themoviedb.org/).

## Tecnologías

| Parte | Tecnologías |
|---|---|
| Frontend | React 19, Vite, React Router, Axios y CSS Modules |
| Backend | Java 21, Spring Boot, Spring Data JPA e Hibernate |
| Base de datos | PostgreSQL |
| Autenticación | JWT y contraseñas protegidas con BCrypt |
| Pruebas | JUnit y Vitest con Testing Library |

## Ejecutar localmente

### Requisitos

- Java 21
- Node.js 22
- PostgreSQL
- Una clave de API de TMDB
- Credenciales SMTP si querés probar la recuperación de contraseña por correo

### 1. Preparar PostgreSQL

Creá una base de datos llamada `FreshCarrots`. La configuración actual del backend usa `localhost:5432`, usuario `postgres` y contraseña `root`, que son los valores por defecto de `DB_URL`, `DB_USERNAME` y `DB_PASSWORD`. Si tus credenciales locales son distintas, definí esas variables en `backend/.env`. No uses esas credenciales de ejemplo en un entorno público.

### 2. Configurar el backend

Copiá `backend/.env.example` como `backend/.env` (este archivo está excluido de Git) y completá al menos:

```properties
TMDB_API_TOKEN=tu-token-de-TMDB
JWT_SECRET=un-secreto-aleatorio-de-al-menos-32-bytes
MAIL_PASSWORD=tu-contraseña-de-aplicacion
```

Para usar una cuenta SMTP distinta de la predeterminada, también podés configurar `MAIL_HOST`, `MAIL_PORT` y `MAIL_USERNAME`. No publiques el archivo `.env` ni incluyas claves reales en el repositorio.

Desde la carpeta `backend`, ejecutá:

```powershell
.\gradlew bootRun
```

El backend queda disponible en `http://localhost:8080` y la API bajo `/api`.

### 3. Configurar e iniciar el frontend

Desde otra terminal:

```powershell
cd frontend
npm ci
npm run dev
```

El frontend usa por defecto `http://localhost:8080/api` como URL de API. Para cambiarla, definí `VITE_API_URL` en `frontend/.env` (ver `frontend/.env.example`). Abrí luego `http://localhost:5173`.

En producción, `VITE_API_URL` se carga en el hosting del frontend antes del build, y el backend necesita `APP_CORS_ORIGINS` y `APP_FRONTEND_URL` con el origen del frontend. `frontend/vercel.json` redirige todas las rutas a `index.html` para que React Router funcione al recargar.

## Tests y build

Backend:

```powershell
cd backend
.\gradlew check
```

Frontend:

```powershell
cd frontend
npm run lint
npm test
npm run build
```

## Documentación

La [documentación del proyecto](DOCUMENTACION.md) contiene información ampliada sobre arquitectura, estructura, decisiones técnicas, API, flujos, pruebas y limitaciones conocidas.

## Créditos y licencia

Este proyecto fue desarrollado en grupo junto a cuatro compañeros para la materia **Elementos de Ingeniería de Software**. Creé este repositorio porque no me fue posible hacer un *fork* del repositorio original, así que no conserva el historial de commits del proyecto original.

El código se distribuye bajo la [licencia MIT](LICENSE). Los nombres, imágenes y demás datos de películas pertenecen a sus respectivos titulares y se muestran mediante los servicios de TMDB.
