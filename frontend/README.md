# StarGym frontend

React 18 + Vite (JavaScript). Talks to the Spring Boot API described in `../API_CONTRACT.md`.

## Run locally
```bash
cp .env.example .env        # set VITE_API_URL (default http://localhost:8080/api)
npm install
npm run dev                 # http://localhost:5173
npm run build               # production bundle in dist/
```
Dev logins (seeded by backend): `owner / Owner@123`, `staff / Staff@123`.

## Docker
```bash
docker build --build-arg VITE_API_URL=http://localhost:8080/api -t stargym-frontend .
docker run -p 3000:80 stargym-frontend
```
nginx serves the build with SPA fallback to `index.html`.

## Notes
- Route guards (role checks) only control what is shown. The backend enforces all permissions.
- The JWT is stored in `localStorage`; any 401 response logs the user out.
- Styles: `src/styles/` (tokens, base, layout, components, pages) using CSS variables.
