# Fresh Carrots — Frontend

SPA en React + Vite del proyecto Fresh Carrots.

La documentación completa (stack, decisiones de diseño, estructura, API y testing) está en
[`../DOCUMENTACION.md`](../DOCUMENTACION.md). Este archivo es solo una guía rápida.

## Configuración

```bash
cp .env.example .env   # VITE_API_URL=http://localhost:8080/api
npm install
```

## Scripts

| Comando | Qué hace |
|---|---|
| `npm run dev` | Servidor de desarrollo en http://localhost:5173 |
| `npm run build` | Build de producción en `dist/` |
| `npm run preview` | Sirve el build para probarlo |
| `npm run lint` | ESLint |
| `npm test` | Tests (Vitest + Testing Library) |
| `npm run test:watch` | Tests en modo observador |

## Convenciones

- Las pantallas no llaman a Axios directamente: usan `src/api/authApi.js`, `moviesApi.js` y `reviewsApi.js`.
- Los mensajes de error del backend (`{ codigo, mensaje }`) se leen con `getErrorMessage` de `src/utils/errors.js`.
- Si cambia un DTO del backend, actualizar `src/types/models.js` y el archivo de `src/api/` correspondiente.
- Cada componente o página tiene su CSS Module en `src/styles/`; los colores están como variables en `global.css`.
- Los tests van al lado del archivo que prueban (`Componente.test.jsx`).
