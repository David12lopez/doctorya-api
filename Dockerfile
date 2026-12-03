FROM eclipse-temurin:25-jdk AS build
WORKDIR /app
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw
COPY src/ src/
# Maven Central limita las descargas desde algunas redes (HTTP 429): se reintenta hasta 3 veces.
RUN ok=0; for i in 1 2 3; do ./mvnw -B -DskipTests package && ok=1 && break; echo "Reintento $i de la compilacion"; sleep 20; done; test "$ok" = 1

FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /app/target/doctorya-0.0.1-SNAPSHOT.jar app.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
