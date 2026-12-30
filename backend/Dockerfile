FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml ./
COPY .mvn/ .mvn/
COPY src/ src/
RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /root/.m2/ai-response-system/com.airesponse/ai-response-backend/target/ai-response-backend-0.0.1-SNAPSHOT.jar app.jar
RUN mkdir -p uploads logs
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
