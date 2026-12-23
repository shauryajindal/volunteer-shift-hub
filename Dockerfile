FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY src ./src
RUN mvn -B -ntp package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN groupadd --system volunteer && useradd --system --gid volunteer volunteer \
    && mkdir -p data && chown volunteer:volunteer data
COPY --from=build /src/target/volunteer-shift-hub-1.0.0.jar app.jar
USER volunteer
ENV APP_BIND_ADDRESS=0.0.0.0
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
