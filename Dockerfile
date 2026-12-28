FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY committee-backend/pom.xml committee-backend/pom.xml
COPY committee-backend/src committee-backend/src
RUN mvn -f committee-backend/pom.xml -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /workspace/committee-backend/target/committee-backend-0.0.1-SNAPSHOT.jar /app/app.jar
ENV PORT=8080
EXPOSE 8080
CMD ["sh", "-c", "java -Dserver.port=${PORT:-8080} -jar /app/app.jar"]