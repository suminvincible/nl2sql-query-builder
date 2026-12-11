# QueryAI React frontend
Requires Node.js 22 LTS (or compatible newer version), npm, and the existing Spring Boot backend on port 8081.

Run `npm install` then `npm run dev`. Open http://localhost:5173.
Vite proxies /api/metadata/count and /api/query/generate to the backend, stripping /api. No backend CORS changes are needed for development.
The catalog metric counts metadata documents, not verified vector records. Model and target labels describe the existing project configuration. Confidence is a heuristic, not accuracy. SQL is not executed.
`npm run build` produces dist/ for deployment; the development proxy does not apply to static production hosting.
