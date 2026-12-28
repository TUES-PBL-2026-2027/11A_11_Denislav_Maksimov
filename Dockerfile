# Builds the application with JDK 21 and runs it on a smaller image that has only the Java runtime.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN ./mvnw -q -B dependency:go-offline
COPY src src
RUN ./mvnw -q -B package -DskipTests

FROM eclipse-temurin:21-jre
RUN useradd --system --home-dir /app clinic
WORKDIR /app
# Appointments are compared with the local time, and a container runs in UTC by default
ENV TZ=Europe/Sofia
COPY --from=build /src/target/clinic-1.0.0.jar clinic.jar
# The database and the uploaded files stay outside the image
RUN mkdir data uploads && chown clinic data uploads
USER clinic
VOLUME ["/app/data", "/app/uploads"]
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "clinic.jar"]
