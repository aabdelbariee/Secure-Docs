FROM eclipse-temurin:24-jdk AS build
WORKDIR /src
COPY gradlew settings.gradle build.gradle ./
COPY gradle ./gradle
RUN chmod +x gradlew && ./gradlew --no-daemon --version
COPY src ./src
COPY openapi.yaml ./openapi.yaml
COPY public ./src/main/resources/static
RUN ./gradlew --no-daemon clean test bootJar

FROM eclipse-temurin:24-jre
WORKDIR /app
COPY --from=build /src/build/libs/*.jar /app/app.jar
ENV SERVER_PORT=8080
EXPOSE 8080
USER 10001:10001
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
