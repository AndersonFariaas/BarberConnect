# BarberConnect · frontend (ambiente de demonstração: docker compose --profile app up -d --build)
# Gera o build de produção do Vite e o serve com o nginx, com fallback de SPA e cabeçalhos de segurança.

FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json .npmrc ./
RUN npm ci --no-audit --no-fund
COPY . .
# endereço público da API, embutido no código do navegador (nunca segredos aqui)
ARG VITE_API_URL=http://localhost:8080/api
ENV VITE_API_URL=$VITE_API_URL
RUN npm run build

FROM nginx:stable-alpine
# o nginx substitui ${API_ORIGIN} no modelo ao iniciar o contêiner
COPY nginx.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
