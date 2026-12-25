FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY . .
RUN mvn -B -pl services/merchant-service -am -DskipTests package
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd -r -u 10001 appuser
COPY --from=build /workspace/services/merchant-service/target/neighbourlink-merchant-service-0.2.0-SNAPSHOT.jar app.jar
USER 10001
EXPOSE 8092
ENTRYPOINT ["java","-XX:MaxRAMPercentage=75","-jar","/app/app.jar"]
