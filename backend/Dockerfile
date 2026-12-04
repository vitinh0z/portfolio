FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN ./mvnw -B -q dependency:go-offline
COPY src src
RUN ./mvnw -B -q package -DskipTests

FROM eclipse-temurin:21-jre-alpine
# Preenchidos pelo CI: aparecem em /status. Sem eles, a página mostra "dev".
ARG APP_COMMIT=dev
ARG APP_BUILT_AT
ARG APP_TESTS
ARG APP_COVERAGE
ENV APP_COMMIT=$APP_COMMIT APP_BUILT_AT=$APP_BUILT_AT APP_TESTS=$APP_TESTS APP_COVERAGE=$APP_COVERAGE
RUN addgroup -S app && adduser -S app -G app
USER app
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
