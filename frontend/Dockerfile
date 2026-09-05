# 构建阶段
FROM node:22-alpine@sha256:c610fcdfb1d5b4740dd70c284ed3cb16bb857e0f7166196e36a5501df7a3aa32 AS build

WORKDIR /app

# 跳过 puppeteer 的 Chromium 下载（前端源码未使用），避免构建超时
ENV PUPPETEER_SKIP_DOWNLOAD=true
ENV NODE_OPTIONS=--max-old-space-size=2048

COPY package.json package-lock.json ./

RUN --mount=type=cache,target=/root/.npm,sharing=locked \
    timeout 600 npm ci \
      --registry=https://registry.npmmirror.com \
      --prefer-offline \
      --no-audit \
      --no-fund \
      --foreground-scripts \
      --loglevel=verbose \
      --maxsockets=5 \
      --fetch-retries=2 \
      --fetch-retry-mintimeout=1000 \
      --fetch-retry-maxtimeout=10000 \
      --fetch-timeout=60000

COPY . .

RUN npm run build

# 运行阶段
FROM nginx:1.27-alpine@sha256:65645c7bb6a0661892a8b03b89d0743208a18dd2f3f17a54ef4b76fb8e2f2a10

COPY --from=build /app/dist /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf

EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]
