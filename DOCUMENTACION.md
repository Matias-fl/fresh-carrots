# Fresh Carrots — Documentación del proyecto

> Trabajo práctico de **Elementos de Ingeniería de Software (UNQ)**.
> Aplicación web estilo Letterboxd: buscás películas, las puntuás, escribís reseñas y llevás un diario de lo que viste.

## Índice

1. [Qué es Fresh Carrots](#1-qué-es-fresh-carrots)
2. [Funcionalidades](#2-funcionalidades)
3. [Arquitectura general](#3-arquitectura-general)
4. [Herramientas y librerías: qué son y para qué las usamos](#4-herramientas-y-librerías-qué-son-y-para-qué-las-usamos)
5. [Estructura del repositorio](#5-estructura-del-repositorio)
6. [Toma de decisiones](#6-toma-de-decisiones)
   - [6.1 Organización del backlog](#61-organización-del-backlog)
   - [6.2 Planificación por sprints](#62-planificación-por-sprints)
   - [6.3 Decisiones de planificación](#63-decisiones-de-planificación)
   - [6.4 Decisiones técnicas](#64-decisiones-técnicas)
7. [API REST](#7-api-rest)
8. [Flujos principales](#8-flujos-principales)
9. [Cómo correr el proyecto](#9-cómo-correr-el-proyecto)
10. [Testing e integración continua](#10-testing-e-integración-continua)
11. [Forma de trabajo del equipo](#11-forma-de-trabajo-del-equipo)
12. [Limitaciones conocidas y trabajo futuro](#12-limitaciones-conocidas-y-trabajo-futuro)

---

## 1. Qué es Fresh Carrots

Fresh Carrots es una red social de cine. Cada usuario tiene un **diario** con las películas que vio, la calificación que les puso (de 0.5 a 5 estrellas, con medias estrellas) y lo que opinó. Las reseñas son públicas: en la ficha de cada película se ven las de toda la comunidad y se pueden marcar con "me gusta".

El catálogo de películas **no es propio**: se consulta en tiempo real a la API de [TMDB](https://www.themoviedb.org/) (The Movie Database). Nuestra base de datos guarda solo lo que es de Fresh Carrots: usuarios, reseñas, "me gusta" y tokens de recuperación de contraseña.

## 2. Funcionalidades

| Área | Funcionalidad |
|---|---|
| **Cuenta** | Registro, inicio y cierre de sesión, sesión persistente con JWT, recuperación de contraseña por email, edición de perfil (nombre visible y foto de perfil). |
| **Catálogo** | Búsqueda por título, filtros combinables por año, géneros y plataformas de streaming, paginación ("Cargar más"), carrusel de tendencias de la semana. |
| **Ficha de película** | Sinopsis, duración, puntaje TMDB, géneros, director, elenco, tráiler (YouTube embebido), plataformas donde verla en Argentina, histograma y promedio de valoraciones de la comunidad. |
| **Reseñas** | Calificación con medias estrellas, texto, fecha de visionado, marca de spoiler (el texto se difumina hasta que el lector decide verlo), varias reseñas de la misma película (múltiples visionados), edición, borrado y "me gusta" (no se puede dar "me gusta" a una reseña propia). |
| **Diario** | Listado de reseñas propias, orden por fecha / calificación / título, filtros por rango de fechas y de calificación, estadísticas personales (total e histograma de valoraciones). |
| **Perfiles públicos** | `/perfil/:username` muestra las reseñas de cualquier usuario. |

## 3. Arquitectura general

```mermaid
flowchart LR
    U[Navegador] -->|HTTP :5173| FE[Frontend<br/>React + Vite]
    FE -->|REST/JSON + JWT<br/>:8080/api| BE[Backend<br/>Spring Boot]
    BE -->|JPA/Hibernate| DB[(PostgreSQL)]
    BE -->|REST + Bearer token| TMDB[API de TMDB]
    BE -->|SMTP| MAIL[Servidor de email]
    BE -->|archivos .png| FS[(Disco: uploads/avatars)]
```

Es una arquitectura **cliente-servidor** con dos aplicaciones independientes que se comunican por una API REST:

- **Frontend (SPA):** se ejecuta íntegramente en el navegador. No tiene lógica de negocio crítica; valida formularios para dar feedback rápido, pero la fuente de verdad es siempre el backend.
- **Backend:** organizado en capas.

```text
controller/   → Recibe HTTP, valida DTOs (@Valid), traduce excepciones a códigos HTTP (GlobalExceptionHandler).
servicios/    → Lógica de negocio (registrar reseña, cambiar "me gusta", autenticar, etc.).
modelo/       → Entidades JPA y objetos de dominio (Usuario, Resena, FiltroDiario, FichaPelicula...).
persistencia/ → Repositorios Spring Data JPA (DAO).
client/       → Gateway hacia TMDB (implementa la interfaz de dominio CatalogoPeliculas).
```

## 4. Herramientas y librerías: qué son y para qué las usamos

### Frontend (`frontend/`)

| Herramienta | Qué es | Para qué la usamos |
|---|---|---|
| **React 19** | Librería para construir interfaces con componentes. | Toda la UI. Cada pantalla (`pages/`) y pieza reutilizable (`components/`) es un componente. |
| **Vite 8** | Servidor de desarrollo y empaquetador (bundler). | `npm run dev` levanta la app con recarga instantánea; `npm run build` genera los archivos estáticos optimizados en `dist/`. Reemplaza a Create React App, que está discontinuado. |
| **React Router 7** | Ruteo del lado del cliente. | Mapea URLs a pantallas (`/`, `/peliculas/:id`, `/diario`…), implementa rutas protegidas y guarda búsquedas/filtros en la URL (`useSearchParams`). |
| **Axios** | Cliente HTTP. | Una única instancia (`api/http.js`) con la URL base y dos *interceptores*: uno agrega `Authorization: Bearer <token>` a cada pedido y otro cierra la sesión si el backend responde que el token venció. |
| **React Hook Form** | Manejo de formularios. | Login, registro, recuperación de contraseña y edición de perfil. Evita re-renderizar en cada tecla y simplifica estados como `isSubmitting`. |
| **Zod** + `@hookform/resolvers` | Validación de datos por esquemas. | Define las reglas de cada formulario (email válido, contraseña ≥ 6, contraseñas iguales…) en un solo lugar, con mensajes en español. Las reglas copian las del backend para avisar antes de enviar. |
| **Lucide React** | Set de íconos SVG como componentes. | Todos los íconos de la interfaz. Se importan uno por uno, así el bundle solo incluye los que se usan. |
| **CSS Modules** | Archivos `.module.css` cuyas clases quedan con un nombre único por componente. | Estilos sin colisiones de nombres y sin agregar una librería de estilos. Las variables de color (`--green`, `--surface`…) están en `styles/global.css`. |
| **ESLint** (+ plugins `react-hooks` y `react-refresh`) | Analizador estático de código. | Detecta errores comunes (variables sin usar, dependencias faltantes en `useEffect`, etc.). Corre en el CI. |
| **Vitest** | Framework de tests que usa la misma configuración que Vite. | Tests unitarios y de componentes (`npm test`). |
| **Testing Library** (`react`, `user-event`, `jest-dom`) + **jsdom** | Utilidades para testear componentes como los usaría una persona, y un DOM simulado en Node. | Renderizar pantallas, hacer clic, escribir, y verificar lo que se ve (`toBeInTheDocument`). |

### Backend (`backend/`)

| Herramienta | Qué es | Para qué la usamos |
|---|---|---|
| **Java 21** | Lenguaje (versión LTS). | Records para DTOs inmutables, *pattern matching*, `switch` de expresiones. |
| **Spring Boot 4** | Framework para aplicaciones Java con configuración automática. | Levanta el servidor web embebido, la inyección de dependencias y la configuración desde `application.properties`. |
| **Spring Web MVC** | Módulo web de Spring. | Controllers REST (`@RestController`), `RestClient` para consumir TMDB, manejo global de errores (`@RestControllerAdvice`). |
| **Spring Data JPA** + **Hibernate** | ORM y repositorios automáticos. | Los DAO (`UsuarioDAO`, `ResenaDAO`…) son interfaces; Spring genera la implementación. Los filtros dinámicos del diario usan *Specifications*. |
| **PostgreSQL** | Base de datos relacional. | Persistencia de usuarios, reseñas, "me gusta" y tokens de recuperación. |
| **Bean Validation** (`spring-boot-starter-validation`) | Validación declarativa con anotaciones. | `@NotBlank`, `@Email`, `@DecimalMin("0.5")`, `@PastOrPresent`… en los DTOs de entrada. |
| **JJWT** | Librería para crear y verificar JSON Web Tokens. | Generar el token al hacer login (vence a las 24 h) y validarlo en cada pedido autenticado. |
| **Spring Security Crypto** | Solo el módulo de criptografía de Spring Security. | Guardar contraseñas con **BCrypt** (hash con *salt*), nunca en texto plano. |
| **Spring Mail** | Envío de emails por SMTP. | Mail con el enlace de recuperación de contraseña (válido 15 minutos, de un solo uso). |
| **Lombok** | Generación de código en compilación. | Getters/setters/constructores de las entidades JPA sin escribirlos a mano. |
| **Spring Boot Actuator** | Endpoints de monitoreo. | Chequeo de salud de la aplicación. |
| **Gradle** (wrapper) | Herramienta de build. | Compilar, correr (`bootRun`) y testear (`check`). El *wrapper* (`gradlew`) asegura que todos usen la misma versión sin instalarla. |
| **JUnit 5** + Spring Boot Test | Framework de tests. | Tests de servicios, DAOs y modelo. |

### Servicios externos e infraestructura

| Herramienta | Para qué |
|---|---|
| **TMDB API** | Catálogo, búsqueda, géneros, tendencias, ficha completa, tráileres y plataformas de streaming por región (configurada en **AR**, con idioma `es-AR`). |
| **Git + GitHub** | Control de versiones, Pull Requests y revisión de código. |
| **GitHub Actions** | Integración continua: en cada push o PR a `main`/`dev` corre los tests del backend contra un PostgreSQL real y lint + tests + build del frontend. |

## 5. Estructura del repositorio

```text
.
├── .github/workflows/ci.yml   # Pipeline de integración continua
├── DOCUMENTACION.md           # Este documento
├── README.md                  # Guía rápida para correr el proyecto
├── backend/
│   ├── build.gradle
│   └── src/
│       ├── main/java/com/freshcarrots/backend/
│       │   ├── controller/    # Endpoints REST + DTOs de request/response + GlobalExceptionHandler
│       │   ├── servicios/     # Interfaces de servicio e implementaciones (impl/)
│       │   ├── modelo/        # Dominio: pelicula/, resena/, usuario/
│       │   ├── persistencia/  # Repositorios Spring Data JPA
│       │   └── client/        # TmdbGateway y DTOs de la API de TMDB
│       ├── main/resources/application.properties
│       └── test/              # Tests de servicios, persistencia y modelo
└── frontend/
    ├── package.json
    ├── vite.config.js         # Configuración de Vite y de Vitest
    └── src/
        ├── api/               # Una función por endpoint, agrupadas por dominio
        ├── components/
        │   ├── common/        # Button, Alert, UserAvatar
        │   ├── layout/        # AppShell (navbar + footer)
        │   ├── movies/        # MoviePoster, StarRating, MovieCarousel
        │   ├── profile/       # ProfileEditDialog
        │   ├── reviews/       # ReviewCard, ReviewEditDialog, ReviewLikeButton
        │   ├── routing/       # ProtectedRoute, PublicOnlyRoute
        │   └── stats/         # RatingHistogram
        ├── config/            # URL de la API (VITE_API_URL)
        ├── context/           # AuthContext: estado global de la sesión
        ├── pages/             # Una pantalla por ruta
        ├── styles/            # global.css + un CSS Module por componente/página
        ├── test/              # Configuración común de los tests
        ├── types/             # Documentación JSDoc de los DTOs
        └── utils/             # Formato de fechas, errores, storage, calificaciones
```

Los tests del frontend viven al lado del archivo que prueban (`DiaryPage.jsx` → `DiaryPage.test.jsx`).

## 6. Toma de decisiones

La sección tiene dos partes: primero **cómo planificamos el trabajo** (backlog, sprints y por qué ese orden) y después las **decisiones técnicas** de diseño.

### 6.1 Organización del backlog

El trabajo se gestionó en un tablero de Jira (claves `FC-…`) con tres niveles:

| Nivel | Qué representa | Ejemplo |
|---|---|---|
| **Épica** | Un área grande de la aplicación. | Épica 0: Gestión de cuenta y acceso · Épica 1: Explorar catálogo · Épica 2: Registrar visionado · Épica 3: Gestionar diario |
| **Historia de usuario** | Una funcionalidad con valor para el usuario, con prioridad *High*, *Medium* o *Low*. | `FC-14` Registrar visionado (calificar y reseñar) |
| **Subtarea** | La parte técnica de una historia, siempre dividida en **`[BACKEND]`** y **`[FRONTEND]`**. | `FC-53` [BACKEND] Registrar visionado · `FC-54` [FRONTEND] Registrar visionado |

### 6.2 Planificación por sprints

| Sprint | Objetivo | Historias |
|---|---|---|
| **1** | **Acceso y catálogo básico.** Que un usuario pueda crear su cuenta, entrar y encontrar películas. | Registrar nueva cuenta (`FC-28`) con validaciones · Iniciar sesión (`FC-29`) · Cerrar sesión (`FC-30`) · Ver películas y ficha (`FC-9`) · Buscar películas por título (`FC-8`) · Base del frontend (`FC-33`) |
| **2** | **Núcleo del producto.** Calificar y reseñar, con persistencia en la base de datos. | Registrar visionado: calificar y reseñar (`FC-14`) · Gestionar diario: listar historial (`FC-19`) · Borrar reseña (`FC-20`) |
| **3** | **Enriquecer catálogo y reseñas.** | Editar reseña existente (`FC-21`) · Filtros de búsqueda más completos: año, género, plataformas (`FC-10`) · Póster oficial en la ficha (`FC-12`) · Plataformas de streaming donde ver la película (`FC-11`) · Reseñas de otros usuarios en la ficha (`FC-34`) |
| **4** | **Experiencia de usuario y social.** | Medias estrellas (`FC-15`) · Marcar reseña con advertencia de spoiler (`FC-62`) · Ver el tráiler en la ficha (`FC-13`) · Recuperar contraseña (`FC-31`) · Ver perfil público de otros usuarios (`FC-59`) |
| **5** | **Personalización y análisis del diario.** | Filtrar y ordenar el diario (`FC-23`) · Estadísticas del usuario en el diario (`FC-25`) · Editar perfil: nombre visible y avatar (`FC-32`) · Fecha de visionado al reseñar |

### 6.3 Decisiones de planificación

#### P1. Dividir cada historia en subtareas de backend y frontend

- **Contexto:** el equipo trabaja en paralelo y no todos tocan las dos partes.
- **Decisión:** cada historia de usuario se divide en una subtarea `[BACKEND]` y otra `[FRONTEND]`, que pueden asignarse a personas distintas.
- **Por qué:** permite avanzar en paralelo y deja claro quién es responsable de cada lado. El punto de unión es el contrato de la API (sección 7), que se acuerda al empezar la historia.
- **Consecuencias:** una historia solo está terminada cuando sus dos subtareas lo están. Si una parte se atrasa, la otra puede quedar lista pero sin poder probarse de punta a punta; por eso el frontend maneja con mensajes claros los endpoints que todavía no responden.

#### P2. Primero acceso y catálogo, porque todo lo demás depende de eso

- **Decisión:** el Sprint 1 se dedicó a la autenticación y a buscar y ver películas.
- **Por qué:** una reseña necesita un **usuario** (quién la escribe) y una **película** (sobre qué). Sin login y sin catálogo no se puede construir ni probar ninguna otra funcionalidad. Además, este sprint fijó la infraestructura que usa el resto: JWT, capa `api/` del front, rutas protegidas, integración con TMDB y CI.

#### P3. El núcleo de valor (MVP) antes que las mejoras

- **Decisión:** el Sprint 2 se enfocó solo en registrar, listar y borrar reseñas con persistencia.
- **Por qué:** es lo que hace que la aplicación sea útil (un diario de películas). Al terminar el Sprint 2 ya existía un **producto mínimo viable** de punta a punta: registrarse, buscar una película, reseñarla y verla en el diario. Todo lo posterior mejora algo que ya funciona.

#### P4. Prioridad según el aporte al flujo principal

- **Decisión:** se asignó prioridad a cada historia según cuánto aporta al flujo "buscar → reseñar → ver en el diario".
  - **High:** registrarse, iniciar y cerrar sesión, buscar, ver la ficha, registrar visionado, ver el diario, borrar reseña.
  - **Medium:** editar reseña, filtros de búsqueda, póster, plataformas, medias estrellas, filtrar y ordenar el diario, listas personalizadas, múltiples visionados.
  - **Low:** recuperar contraseña, tráiler, botón de "me gusta", estadísticas, exportar el diario, editar perfil.
- **Por qué:** con tiempo limitado, lo *High* asegura que la aplicación cumpla su objetivo aunque no se llegue a todo lo demás. El orden de los sprints sigue esas prioridades.

#### P5. Refinamientos de experiencia después de tener el flujo estable (Sprints 3 y 4)

- **Decisión:** medias estrellas, spoilers, tráiler y perfiles públicos se dejaron para cuando el flujo principal estaba completo y probado.
- **Por qué:** son mejoras sobre funcionalidades que ya existían. Por ejemplo, las medias estrellas cambian cómo se valida y se muestra una calificación que ya funcionaba con estrellas enteras. Hacerlas antes habría implicado retrabajo mientras el modelo de reseña todavía cambiaba.

#### P6. Personalización y estadísticas al final (Sprint 5)

- **Decisión:** filtros y orden del diario, estadísticas personales y edición de perfil quedaron para el último sprint.
- **Por qué:** recién tienen sentido cuando el usuario acumuló reseñas; un diario con pocas entradas no necesita filtros ni histograma. Además, reutilizan piezas existentes: el histograma de la ficha de película (`RatingHistogram`) y los endpoints del diario.

#### P7. Lo que quedó en el backlog

- **Listas personalizadas** (`FC-22`) y **exportar el diario** (`FC-26`) no se implementaron: no forman parte del flujo principal y su prioridad era *Medium* y *Low*. Quedan como trabajo futuro (sección 12).

### 6.4 Decisiones técnicas

Cada decisión sigue el formato: **contexto → decisión → por qué → consecuencias**.

#### D1. Separar frontend y backend en dos aplicaciones

- **Contexto:** el equipo se dividió por partes y queríamos poder trabajar en paralelo.
- **Decisión:** SPA en React por un lado y API REST en Spring Boot por el otro, en el mismo repositorio (monorepo) pero con builds independientes.
- **Por qué:** cada parte se puede desarrollar, correr y testear por separado; el contrato entre ambas es la API (sección 7). El monorepo hace que un cambio de contrato (DTO + pantalla) entre en un único PR.
- **Consecuencias:** hay que configurar CORS y mantener sincronizados los DTOs con el front (documentados en `frontend/src/types/models.js`).

#### D2. No guardar el catálogo: consultar TMDB en tiempo real

- **Contexto:** cargar y mantener miles de películas, pósters, plataformas y tráileres no es viable.
- **Decisión:** el backend actúa de intermediario con TMDB. El dominio define la interfaz `CatalogoPeliculas` y `TmdbGateway` la implementa.
- **Por qué:** datos siempre actualizados y en español. Pasar por el backend (y no llamar a TMDB desde el navegador) **oculta el token de TMDB** y nos permite adaptar las respuestas a nuestros DTOs. La interfaz permite cambiar de proveedor o usar un doble en los tests sin tocar los servicios.
- **Consecuencias:** si TMDB no responde, el backend devuelve `503 CATALOGO_NO_DISPONIBLE`. Las reseñas guardan una **copia mínima** de la película (id, título, año, póster) para que el diario se pueda mostrar sin pedirle cada película a TMDB.

#### D3. Autenticación con JWT sin estado

- **Contexto:** necesitamos saber quién hace cada pedido.
- **Decisión:** al iniciar sesión el backend firma un JWT (HS256, vence en 24 h) con el id del usuario. El frontend lo guarda en `localStorage` y lo manda en `Authorization: Bearer …`.
- **Por qué:** no hay sesiones en memoria del servidor, es simple de implementar con JJWT y funciona bien entre dos aplicaciones separadas.
- **Consecuencias:** el logout es solo del lado del cliente (se descarta el token). `localStorage` es accesible desde JavaScript, así que un XSS podría robar el token; React escapa todo el contenido por defecto y no usamos `dangerouslySetInnerHTML`, lo que reduce ese riesgo.

#### D4. Cerrar la sesión solo cuando el token venció (no ante cualquier 401)

- **Contexto:** el interceptor original cerraba la sesión ante cualquier `401`. Eso también pasaba con "email o contraseña incorrectos" o con un token de recuperación vencido, así que se terminó comentando y la app dejó de detectar sesiones vencidas.
- **Decisión:** el backend responde los errores como `{ codigo, mensaje }`; el interceptor solo cierra la sesión si el código es `TOKEN_INVALIDO` **y** el pedido había enviado un token (`isExpiredSessionError` en `api/http.js`).
- **Consecuencias:** con un token vencido, el usuario vuelve al login automáticamente; los demás 401 se muestran como un error común.

#### D5. Formato de error único en el backend

- **Decisión:** todas las excepciones de negocio se traducen en `GlobalExceptionHandler` a `ErrorDTO(codigo, mensaje)` con el status HTTP correspondiente (400, 401, 404, 413, 503, 500).
- **Por qué:** el front puede mostrar el `mensaje` directamente y decidir por `codigo` sin depender del texto. `utils/errors.js` (`getErrorMessage`) centraliza esa lectura.

#### D6. Capa `api/` en el frontend, separada por dominio

- **Decisión:** ninguna pantalla llama a Axios directamente; usan `authApi`, `moviesApi` y `reviewsApi`.
- **Por qué:** si cambia un endpoint, se corrige en un solo archivo. También facilita los tests (se reemplaza `authApi.login` por un *mock*).

#### D7. Estado global mínimo con Context API

- **Decisión:** solo la sesión (usuario + token) es global, en `AuthContext`. El resto del estado vive en cada pantalla.
- **Por qué:** no hay datos compartidos complejos que justifiquen Redux, Zustand o React Query. Menos dependencias y menos conceptos para el equipo.
- **Consecuencias:** algunas pantallas repiten la lógica de "cargando / error / datos". Si la app crece, React Query sería el siguiente paso (cache y reintentos).

#### D8. Filtros y orden en la URL

- **Decisión:** la búsqueda del catálogo (`/?query=…&generos=18&generos=35`) y el orden/filtros del diario (`/diario?orden=calificacion:desc&calificacionMin=4`) se guardan como *query params*.
- **Por qué:** recargar la página o usar "atrás" no pierde los filtros, y una búsqueda se puede compartir con un link.

#### D9. Filtrado y orden del diario en el backend

- **Contexto:** el diario puede tener muchas reseñas.
- **Decisión:** `GET /reviews/me` recibe `orden`, `direccion`, `fechaDesde`, `fechaHasta`, `calificacionMin` y `calificacionMax`; el backend arma la consulta con JPA *Specifications* y valida el filtro en `FiltroDiario`.
- **Por qué:** la base de datos filtra y ordena de forma eficiente; el front valida lo mismo antes de enviar (`validateDiaryFilters`) solo para dar feedback inmediato.

#### D10. Validación en ambos lados con las mismas reglas

- **Decisión:** Zod en el front, Bean Validation en el back, con reglas equivalentes (contraseña ≥ 6, usuario entre 3 y 30 caracteres, calificación 0.5–5, texto ≤ 5000, avatar JPG/PNG ≤ 2 MB).
- **Por qué:** la validación del front es por experiencia de usuario (respuesta instantánea, en español); la del back es por seguridad (el front se puede saltear). Los formularios de autenticación usan `noValidate` para que siempre se vean los mensajes de Zod y no los globos nativos del navegador, que cambian según el idioma y el navegador.

#### D11. Medias estrellas y `Double` para la calificación

- **Decisión:** la calificación es un `Double` entre 0.5 y 5 en pasos de 0.5. `StarRating` divide cada estrella en dos botones invisibles (mitad izquierda y derecha).
- **Por qué:** es la escala que usa Letterboxd y la que esperan los usuarios. Las estadísticas se agrupan por esos 10 valores (`porCalificacion`), lo que da el histograma.

#### D12. Avatares subidos al servidor y recodificados

- **Decisión:** `POST /auth/me/avatar` recibe la imagen, verifica que realmente sea JPG/PNG (leyendo el contenido, no la extensión), limita tamaño y dimensiones, **la vuelve a codificar como PNG** y la guarda con un nombre UUID. Después `PUT /auth/me` asocia esa ruta al usuario.
- **Por qué:** recodificar descarta metadatos (por ejemplo, la ubicación GPS de una foto) y cualquier contenido malicioso oculto en el archivo; el nombre UUID evita que se pisen archivos o se adivinen rutas. Separar "subir" de "guardar perfil" permite mostrar una vista previa y cancelar.
- **Consecuencias:** las imágenes viven en disco (`uploads/avatars`, ignorado por git). En producción convendría un almacenamiento de objetos (S3 o similar).

#### D13. Spoilers ocultos del lado del cliente

- **Decisión:** la reseña llega completa con `spoiler: true` y el front la muestra difuminada con un botón "Mostrar reseña". Las reseñas propias nunca se ocultan.
- **Por qué:** es una preferencia de lectura, no información privada, así que no hace falta un endpoint aparte.

#### D14. CSS Modules en lugar de una librería de componentes

- **Decisión:** estilos propios con CSS Modules y variables CSS, tema oscuro.
- **Por qué:** identidad visual propia, cero dependencias extra y sin colisiones de clases. MUI o Tailwind agregaban una curva de aprendizaje que no se justificaba para el tamaño del proyecto.

#### D15. Tests automáticos en ambos lados y CI obligatorio

- **Decisión:** JUnit en el backend y Vitest + Testing Library en el frontend; GitHub Actions corre todo en cada PR.
- **Por qué:** evita que un cambio en `dev` rompa algo que ya funcionaba. Los tests del front prueban comportamiento visible (lo que la persona ve y hace), no detalles de implementación, así sobreviven a refactors.

## 7. API REST

Base: `http://localhost:8080/api`. 🔒 = requiere `Authorization: Bearer <token>`. (🔓) = el token es opcional; si se envía, la respuesta indica si a ese usuario le gusta cada reseña.

### Autenticación y cuenta — `/auth`

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/auth/register` | Crea un usuario `{ username, email, password }`. |
| POST | `/auth/login` | Devuelve `{ token, usuario }`. |
| GET 🔒 | `/auth/me` | Usuario actual. |
| PUT 🔒 | `/auth/me` | Actualiza `{ nombreVisible, avatarUrl }`. |
| POST 🔒 | `/auth/me/avatar` | Sube una imagen (multipart, campo `archivo`). Devuelve `{ avatarUrl }`. |
| POST | `/auth/forgot-password` | Envía el email de recuperación `{ email }`. Responde lo mismo exista o no la cuenta. |
| POST | `/auth/reset-password` | Cambia la contraseña `{ token, password }`. |
| GET | `/avatars/:nombre` | Imagen de perfil subida. |

### Películas — `/peliculas`

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/peliculas/buscar?query&page&anio&generos&plataformas` | Búsqueda paginada. `generos` y `plataformas` se repiten para varios valores. Sin `query` devuelve la cartelera. |
| GET | `/peliculas/trending` | Tendencias de la semana. |
| GET | `/peliculas/generos` | Lista de géneros (para los filtros). |
| GET | `/peliculas/plataformas` | Plataformas disponibles en la región. |
| GET | `/peliculas/:id` | Ficha completa. |
| GET | `/peliculas/:id/disponibilidad` | Plataformas de suscripción y alquiler. |
| GET | `/peliculas/:id/estadisticas` | `{ promedio, totalResenas, porCalificacion }` de la comunidad. |

### Reseñas — `/reviews`

| Método | Ruta | Descripción |
|---|---|---|
| POST 🔒 | `/reviews` | Crea una reseña `{ peliculaId, calificacion, texto, spoiler, fecha }`. Título, año y póster los toma el backend de TMDB. |
| GET 🔒 | `/reviews/me?orden&direccion&fechaDesde&fechaHasta&calificacionMin&calificacionMax&page&size` | Diario propio filtrado y ordenado, paginado (`size` 20 por defecto, máx. 50): `{ content, number, size, totalElements, totalPages }`. |
| GET 🔒 | `/reviews/:id` | Detalle de una reseña propia. |
| PUT 🔒 | `/reviews/:id` | Edita `{ calificacion, texto, spoiler }` (solo el autor). |
| DELETE 🔒 | `/reviews/:id` | Borra (solo el autor). |
| PUT 🔒 | `/reviews/:id/me-gusta` | Body `true`/`false`. |
| GET (🔓) | `/reviews/pelicula/:peliculaId?page&size` | Reseñas de una película, paginadas (`size` 10 por defecto, máx. 50), con la misma forma de página. |
| GET (🔓) | `/reviews/usuario/:usuario?page&size` | Reseñas de un usuario, paginadas (`size` 10 por defecto, máx. 50), con la misma forma de página más `totalLikes`. |
| GET | `/reviews/usuario/:usuario/estadisticas` | `{ totalResenas, porCalificacion }` del usuario. |

### Errores

```json
{ "codigo": "TOKEN_INVALIDO", "mensaje": "El token es inválido o ha expirado." }
```

| Status | Códigos |
|---|---|
| 400 | `DATOS_INVALIDOS`, `PARAMETRO_INVALIDO`, `CUERPO_INVALIDO`, `AVATAR_INVALIDO`, `ARCHIVO_REQUERIDO` |
| 401 | `TOKEN_REQUERIDO` (falta el header), `TOKEN_INVALIDO`, `CREDENCIALES_INVALIDAS`, `TOKEN_RECUPERACION_INVALIDO` |
| 404 | `RESENA_NO_ENCONTRADA`, `PELICULA_NO_ENCONTRADA`, `RECURSO_NO_ENCONTRADO` |
| 405 | `METODO_NO_PERMITIDO` |
| 409 | `IDENTIFICADOR_EN_USO` |
| 413 | `ARCHIVO_DEMASIADO_GRANDE` |
| 429 | `DEMASIADOS_INTENTOS` (más de 10 POST en 5 minutos desde la misma IP a login, registro o recuperación de contraseña) |
| 500 | `ERROR_INTERNO` |
| 503 | `CATALOGO_NO_DISPONIBLE` |

## 8. Flujos principales

### Inicio de sesión y sesión persistente

```mermaid
sequenceDiagram
    participant U as Usuario
    participant FE as Frontend
    participant BE as Backend
    U->>FE: email + contraseña
    FE->>FE: Valida con Zod
    FE->>BE: POST /auth/login
    BE->>BE: BCrypt.matches + genera JWT (24 h)
    BE-->>FE: { token, usuario }
    FE->>FE: Guarda token y usuario en localStorage
    Note over FE: Al recargar la página
    FE->>BE: GET /auth/me (Bearer token)
    alt token válido
        BE-->>FE: usuario
    else token vencido
        BE-->>FE: 401 TOKEN_INVALIDO
        FE->>FE: Borra la sesión → /login
    end
```

### Recuperación de contraseña

1. `/recuperar-contrasenia` → `POST /auth/forgot-password`. El backend responde siempre el mismo mensaje (no revela si el email existe).
2. Si existe, invalida los enlaces pedidos antes, genera un token UUID válido por 15 minutos y, después de confirmar la transacción y en segundo plano, manda un email con `{APP_FRONTEND_URL}/reset-password?token=…`. Si el envío falla, solo queda en el log.
3. `/reset-password` → `POST /auth/reset-password`. El token queda marcado como usado.

### Registrar una película vista

1. En `/peliculas/:id` el usuario elige estrellas, escribe la reseña, la fecha de visionado (por defecto hoy, no puede ser futura) y si tiene spoilers.
2. `POST /reviews` guarda la reseña con una copia de título, año y póster, que el backend toma de TMDB a partir del `peliculaId` (no los acepta del cliente).
3. La reseña aparece arriba de la lista y se recargan las estadísticas de la película.

### Editar el perfil

1. En el diario, "Editar perfil" abre un diálogo con vista previa del avatar.
2. Si se eligió una imagen nueva: `POST /auth/me/avatar` → `{ avatarUrl }`.
3. `PUT /auth/me` con `{ nombreVisible, avatarUrl }`. El `AuthContext` se actualiza y la barra de navegación muestra el nuevo nombre y foto.

## 9. Cómo correr el proyecto

### Requisitos

- Java 21
- Node.js 22 (o 20.19+)
- PostgreSQL 16 con una base llamada `FreshCarrots` (usuario `postgres` / contraseña `root` por defecto)
- Un token de lectura de la API de TMDB (gratis registrándose en themoviedb.org)

### Variables de entorno del backend

| Variable | Para qué | Por defecto |
|---|---|---|
| `TMDB_API_TOKEN` | Token de lectura (v4) de TMDB. **Obligatoria** para el catálogo. | — |
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | Conexión a PostgreSQL. | `jdbc:postgresql://localhost:5432/FreshCarrots`, `postgres`, `root` |
| `APP_CORS_ORIGINS` | Orígenes del frontend que pueden llamar a la API, separados por coma. | `http://localhost:5173` |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME` | Configuración SMTP para la recuperación de contraseña. | `smtp.gmail.com`, `587`, `support.freshcarrots@gmail.com` |
| `MAIL_PASSWORD` | Contraseña de aplicación de la cuenta SMTP. **Obligatoria; no tiene valor por defecto.** | — |
| `JWT_SECRET` | Clave aleatoria para firmar los JWT. **Obligatoria; debe tener al menos 32 bytes y no tiene valor por defecto.** | — |
| `AVATAR_DIRECTORY` | Carpeta donde se guardan los avatares. | `uploads/avatars` |
| `APP_FRONTEND_URL` | Origen del frontend para el enlace del email de recuperación. | `http://localhost:5173` |
| `SEED_DEMO_PASSWORD` | Contraseña de las cuentas demo que crea el seeder. Sin valor, se usa una aleatoria y nadie puede entrar a esas cuentas. | — |
| `SEED_PELICULAS` | Películas populares que siembra el primer arranque (se suma un 10 % de mejor calificadas). Cambiarlo no vuelve a sembrar una base ya cargada. | `500` |

En lugar de exportarlas en cada terminal, se pueden escribir en un archivo `backend/.env` (formato `CLAVE=valor`, **sin comillas**), que el backend lee al arrancar (`spring.config.import` en `application.properties`). Ese archivo está en `.gitignore`: cada integrante tiene el suyo y nunca se sube. `JWT_SECRET` debe ser un secreto nuevo, aleatorio y de al menos 32 bytes; al cambiarlo, los JWT emitidos anteriormente dejan de ser válidos.

```properties
TMDB_API_TOKEN=eyJhbGciOi...
```

### Backend

La base de datos tiene que existir antes de arrancar (Hibernate crea las tablas, pero no la base):

```bash
psql -U postgres -c 'CREATE DATABASE "FreshCarrots";'
```

```bash
cd backend
./gradlew bootRun      # En Windows: .\gradlew bootRun
```

Queda escuchando en `http://localhost:8080`. Hibernate crea o actualiza las tablas solo (`ddl-auto=update`).

### Frontend

```bash
cd frontend
cp .env.example .env   # VITE_API_URL=http://localhost:8080/api
npm install
npm run dev
```

Abrir `http://localhost:5173`.

### Scripts del frontend

| Comando | Qué hace |
|---|---|
| `npm run dev` | Servidor de desarrollo con recarga en caliente. |
| `npm run build` | Build de producción en `dist/`. |
| `npm run preview` | Sirve el build para probarlo. |
| `npm run lint` | ESLint sobre todo el proyecto. |
| `npm test` | Corre todos los tests una vez. |
| `npm run test:watch` | Tests en modo observador mientras se desarrolla. |

## 10. Testing e integración continua

### Backend

`./gradlew check` corre los tests JUnit: servicios (`UsuarioServiceTest`, `ResenaServiceTest`, `DiarioServiceTest`, `PerfilTest`, `AvatarTest`), persistencia (`UsuarioDAOTest`, `ResenaDAOTest`) y modelo (`FiltroBusquedaTest`, `FiltroDiarioTest`). Necesitan una base PostgreSQL.

### Frontend

`npm test` corre Vitest con jsdom. Qué se prueba:

| Archivo | Qué verifica |
|---|---|
| `utils/*.test.js` | Formato de fechas sin desfase de zona horaria, lectura del `ErrorDTO`, distribución y promedio de calificaciones, URLs de avatares. |
| `api/http.test.js` | Que solo `TOKEN_INVALIDO` cierre la sesión (y no un login fallido). |
| `api/api.test.js` | Parámetros repetidos en la búsqueda, filtros vacíos omitidos en el diario. |
| `components/movies/StarRating.test.jsx` | Selección de medias estrellas y modo solo lectura. |
| `components/routing/ProtectedRoute.test.jsx` | Redirecciones según haya sesión o no, y descarte de un token rechazado. |
| `components/profile/ProfileEditDialog.test.jsx` | Validación de imagen y nombre, subida de avatar antes de guardar el perfil. |
| `pages/LoginPage.test.jsx` | Validaciones, credenciales incorrectas, guardado del token y navegación. |
| `pages/DiaryPage.test.jsx` | Lectura de filtros desde la URL, orden y filtros enviados al backend, estados vacío y de error. |

Los tests reemplazan las llamadas HTTP con `vi.spyOn(authApi, …)`, así no necesitan el backend levantado.

### Pipeline (`.github/workflows/ci.yml`)

Se ejecuta en cada push y Pull Request a `main` o `dev`:

- **backend:** levanta un contenedor `postgres:16`, instala Java 21 y corre `./gradlew check`.
- **frontend:** instala Node 22, `npm ci`, `npm run lint`, `npm test` y `npm run build`.

Si algún paso falla, el PR queda marcado en rojo y no debería mergearse.

## 11. Forma de trabajo del equipo

- **Planificación:** sprints con un tablero de Jira organizado en épicas, historias de usuario y subtareas `[BACKEND]`/`[FRONTEND]` (ver 6.1 y 6.2). Cada subtarea tiene una persona asignada.
- **Ramas:** `main` (versión estable/entregable), `dev` (integración) y una rama por funcionalidad (`feature/…`, `feat/…`). Cada funcionalidad entra a `dev` por Pull Request; `dev` pasa a `main` en cada entrega.
- **Commits:** en español, en primera persona y describiendo el cambio ("agrego filtrado y ordenamiento a la capa de service").
- **Idioma del código:** el dominio está en español (`Resena`, `calificacion`, `peliculaId`) porque es el idioma del enunciado y del equipo; los nombres técnicos genéricos de React se mantienen en inglés (`ReviewCard`, `useAuth`). El diario personal (`ResenaResumenResponse`) ya llega con nombres de presentación en inglés (`movieTitle`, `rating`) porque así lo consume `ReviewCard`.
- **Contrato front/back:** cualquier cambio en un DTO se refleja en `frontend/src/types/models.js` y en el archivo de `frontend/src/api/` correspondiente.

## 12. Limitaciones conocidas y trabajo futuro

### Backlog pendiente

- **Listas personalizadas** (`FC-22`): que cada usuario arme listas de películas (por ejemplo, "Para ver" o "Favoritas de terror").
- **Exportar el diario** (`FC-26`) a otros formatos (CSV, PDF).

### Seguridad (prioridad alta)

- **Credenciales expuestas:** algunas credenciales se subieron al repositorio anteriormente; deben considerarse comprometidas y revocarse o rotarse.

### Backend

- `ResenaUpdateRequest` no acepta `fecha`, así que la fecha de visionado no se puede corregir al editar una reseña.

### Frontend

- `MovieDetailPage` concentra mucha lógica (ficha, disponibilidad, reseñas, estadísticas, tráiler); se podría dividir en componentes más chicos.
- El token se guarda en `localStorage` (ver D3). Una alternativa más robusta sería una cookie `HttpOnly`, que requiere cambios en el backend.
