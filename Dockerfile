FROM node:22-alpine AS web
WORKDIR /app/web
COPY web/package*.json ./
RUN npm ci
COPY web ./
RUN npm run build

FROM maven:3-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml ./
COPY src ./src
COPY --from=web /app/src/main/resources/static ./src/main/resources/static
RUN mvn --batch-mode --no-transfer-progress package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/access-review-1.0.0.jar app.jar
RUN useradd --no-create-home app && mkdir data && chown app data
USER app
EXPOSE 8080
CMD ["java", "-jar", "app.jar"]
