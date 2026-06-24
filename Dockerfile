FROM maven:3.9.15-eclipse-temurin-26 AS build

WORKDIR /workspace
COPY pom.xml .
RUN mvn --batch-mode --no-transfer-progress dependency:go-offline

COPY src src
RUN mvn --batch-mode --no-transfer-progress -DskipTests clean package

FROM tomcat:9.0-jdk17-temurin AS rest-api

RUN rm -rf /usr/local/tomcat/webapps/*
COPY --from=build /workspace/target/event-management-api.war /usr/local/tomcat/webapps/event-management-api.war

EXPOSE 8080
CMD ["catalina.sh", "run"]

FROM eclipse-temurin:17-jre AS mcp-http

WORKDIR /app
COPY --from=build /workspace/target/event-management-mcp-http.jar /app/event-management-mcp-http.jar

EXPOSE 8090
ENTRYPOINT ["java", "-jar", "/app/event-management-mcp-http.jar"]
