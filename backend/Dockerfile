FROM eclipse-temurin:21-jdk-alpine AS build

WORKDIR /workspace
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY backend/pom.xml backend/pom.xml
RUN ./mvnw --batch-mode --no-transfer-progress -pl backend -am dependency:go-offline

COPY backend/src backend/src
RUN ./mvnw --batch-mode --no-transfer-progress -pl backend -am package -DskipTests

FROM eclipse-temurin:21-jre-alpine

RUN addgroup -S orderflow && adduser -S orderflow -G orderflow
WORKDIR /app
COPY --from=build /workspace/backend/target/orderflow-backend-*.jar app.jar
USER orderflow

EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
