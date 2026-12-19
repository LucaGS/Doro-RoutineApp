# Build-Stage: Angular bauen
FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npx ng build --configuration production

# Run-Stage: nginx liefert das Dashboard aus und leitet /api an das Backend weiter
FROM nginx:1.29-alpine
ENV PORT=8080
ENV BACKEND_URL=https://spring-boot-production-3256.up.railway.app
COPY nginx.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /app/dist/admin-dashboard/browser /usr/share/nginx/html
EXPOSE 8080
