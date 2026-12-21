FROM node:24-bookworm-slim AS ui
WORKDIR /build/frontend
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

FROM maven:3.9.12-eclipse-temurin-21 AS build
WORKDIR /build/backend
COPY backend/ ./
COPY --from=ui /build/frontend/dist /build/frontend/dist
RUN mvn -B -ntp verify

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN mkdir -p /app/data && chown -R 10001:10001 /app
COPY --from=build /build/backend/target/preptoplaced-0.4.1.jar /app/app.jar
USER 10001
EXPOSE 8090
ENTRYPOINT ["java","-jar","app.jar"]
