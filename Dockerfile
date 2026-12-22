FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace

COPY gradlew build.gradle settings.gradle ./
COPY gradle/ gradle/
COPY src/ src/

RUN sed -i 's/\r$//' gradlew \
    && sh ./gradlew --no-daemon test bootJar

FROM eclipse-temurin:25-jre
WORKDIR /app

COPY --from=build /workspace/build/libs/account-service-*.jar app.jar

USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
