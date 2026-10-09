# Bağlam depo köküdür. Üretim API veya admin imajını değiştirmez.
FROM node:22-bookworm-slim AS build
WORKDIR /repo
RUN corepack enable && corepack prepare pnpm@11.25.0 --activate
COPY package.json pnpm-lock.yaml pnpm-workspace.yaml ./
COPY apps/web ./apps/web
RUN pnpm install --filter @yonababy/web... --frozen-lockfile
RUN pnpm --filter @yonababy/web build

FROM node:22-bookworm-slim AS run
WORKDIR /repo
ENV NODE_ENV=production
ENV PORT=3002
ENV HOSTNAME=0.0.0.0
COPY --from=build /repo/apps/web/.next/standalone ./
COPY --from=build /repo/apps/web/.next/static ./apps/web/.next/static
COPY --from=build /repo/apps/web/public ./apps/web/public
EXPOSE 3002
CMD ["node", "apps/web/server.js"]
