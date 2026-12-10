# Fresh Carrots

Proyecto para la materia **Elementos de Ingeniería de Software (UNQ)**: una aplicación estilo Letterboxd para buscar películas, puntuarlas, reseñarlas y llevar un diario de lo que viste.

📄 **Documentación completa del TP** (arquitectura, herramientas, toma de decisiones, API, testing): [DOCUMENTACION.md](DOCUMENTACION.md)

## Cómo correrlo

Requisitos: Java 21, Node.js 22, PostgreSQL con una base `FreshCarrots` y un token de la API de TMDB.

**Backend** (en una terminal):

```bash
cd backend
TMDB_API_TOKEN='<tu-token>' \
MAIL_PASSWORD='<tu-contraseña-de-aplicación>' \
JWT_SECRET='<secreto-aleatorio-de-al-menos-32-bytes>' \
./gradlew bootRun
```

En Windows (PowerShell):

```powershell
cd backend
$env:TMDB_API_TOKEN = '<tu-token>'
$env:MAIL_PASSWORD = '<tu-contraseña-de-aplicación>'
$env:JWT_SECRET = '<secreto-aleatorio-de-al-menos-32-bytes>'
.\gradlew bootRun
```

**Frontend** (en otra terminal):

```bash
cd frontend
npm install
npm run dev
```

Abrir http://localhost:5173.

## Tests

```bash
cd backend && ./gradlew check
cd frontend && npm run lint && npm test
```
