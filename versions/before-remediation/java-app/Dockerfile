FROM eclipse-temurin:24-jdk AS build
WORKDIR /src
COPY versions/before-remediation/java-app/gradlew ./gradlew
COPY versions/before-remediation/java-app/settings.gradle ./settings.gradle
COPY versions/before-remediation/java-app/build.gradle ./build.gradle
COPY versions/before-remediation/java-app/gradle ./gradle
RUN chmod +x gradlew && ./gradlew --no-daemon --version
COPY versions/before-remediation/java-app/src ./src
# Package the shared React build as Spring Boot static resources in the vulnerable image too.
COPY public ./src/main/resources/static
RUN ./gradlew --no-daemon clean test bootJar

FROM eclipse-temurin:24-jre
WORKDIR /app
COPY --from=build /src/build/libs/*.jar /app/app.jar
EXPOSE 8080
ENV SERVER_ADDRESS=0.0.0.0 SERVER_PORT=8080
USER 10001:10001
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
