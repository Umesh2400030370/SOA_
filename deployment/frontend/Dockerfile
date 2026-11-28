FROM node:22-alpine AS build

WORKDIR /app

COPY ["frontend soa/package.json", "frontend soa/package-lock.json", "./"]

RUN npm ci

COPY ["frontend soa/src", "./src"]
COPY ["frontend soa/public", "./public"]
COPY ["frontend soa/index.html", "./index.html"]
COPY ["frontend soa/vite.config.js", "./vite.config.js"]

ENV VITE_API_BASE_URL=""

RUN npm run build

FROM caddy:2-alpine

COPY --from=build /app/dist /srv
COPY deployment/frontend/Caddyfile /etc/caddy/Caddyfile

EXPOSE 80
