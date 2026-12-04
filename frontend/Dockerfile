FROM node:20-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
# .env.production 里是外网占位地址，容器内改走 nginx 同源反代 /api；.local 优先级更高
RUN printf 'VITE_H5_API_BASE=/api\n' > .env.production.local \
 && npm run build:h5

FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/build/h5 /usr/share/nginx/html
EXPOSE 80