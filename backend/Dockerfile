FROM eclipse-temurin:21-jre

WORKDIR /app
COPY app.jar app.jar

ENTRYPOINT ["java", "-Xmx1g", "-jar", "/app/app.jar"]