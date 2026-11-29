FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY eureka-server/pom.xml ./pom.xml
COPY eureka-server/src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /workspace/target/eureka-server-1.0.0.jar app.jar
ENV PORT=10000
ENTRYPOINT ["sh", "-c", "exec java -XX:MaxRAMPercentage=65 -Dserver.port=${PORT:-10000} -jar /app/app.jar"]
