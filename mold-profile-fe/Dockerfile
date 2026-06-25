# syntax=docker/dockerfile:1

# ---- Build stage: build tĩnh bằng Node ----
FROM node:22-alpine AS build
WORKDIR /app

# Build-time config — bake vào bundle. Override: docker build --build-arg VITE_API_BASE=...
# VITE_API_BASE tương đối (/api/v1) vì nginx reverse-proxy sang backend (same-origin, không CORS).
ARG VITE_API_BASE=/api/v1
ARG VITE_USE_MOCK=false
ARG VITE_LOG_LEVEL=warn
ENV VITE_API_BASE=$VITE_API_BASE \
    VITE_USE_MOCK=$VITE_USE_MOCK \
    VITE_LOG_LEVEL=$VITE_LOG_LEVEL

# Cài deps trước (tận dụng layer cache khi chỉ đổi source).
COPY package.json package-lock.json ./
RUN npm ci

COPY . .
RUN npm run build

# ---- Runtime stage: serve bằng Nginx ----
FROM nginx:alpine AS runtime
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
# nginx:alpine đã có CMD ["nginx", "-g", "daemon off;"]
