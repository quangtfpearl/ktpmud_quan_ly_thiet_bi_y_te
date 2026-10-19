# Official images are pinned to the verified manifest digests from 2026-10-19.
FROM node:24.19.0-bookworm-slim@sha256:a9f5f7c91a432850b2a8a7797adf5eadb6c733ceed61167806cee7ea7fbc29df AS web
WORKDIR /app/frontend
RUN npm install --global pnpm@11.25.0
COPY frontend/package.json frontend/pnpm-lock.yaml ./
RUN pnpm install --frozen-lockfile
COPY frontend/index.html frontend/tsconfig.json frontend/vite.config.js ./
COPY frontend/src ./src
COPY frontend/public ./public
RUN pnpm run build

FROM maven:3.9.11-eclipse-temurin-21@sha256:6fdc855a6ed81d288ca7ca37ac6ff5e9308b612485c0801d70b25a858c83d237 AS backend
WORKDIR /app
COPY backend/pom.xml backend/pom.xml
COPY backend/src/main backend/src/main
COPY --from=web /app/frontend/dist frontend/dist
# Tests are run locally before publishing. Build stages contain no DB credentials.
RUN mvn -B -ntp -f backend/pom.xml -Pbundle-web -Dmaven.test.skip=true package

FROM eclipse-temurin:21-jre-jammy@sha256:affcab5356e1270ac35d2361ee83135af2f03e8d580eca78a6d5d6fdbf048db0
WORKDIR /app
ENV SPRING_PROFILES_ACTIVE=cloud
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=65 -XX:InitialRAMPercentage=15 -Dfile.encoding=UTF-8"
COPY --from=backend --chown=10001:10001 /app/backend/target/qltbyt-backend-0.1.0-SNAPSHOT.jar app.jar
USER 10001:10001
EXPOSE 10000
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
