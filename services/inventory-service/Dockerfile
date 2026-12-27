FROM maven:3.10-eclipse-temurin-25
WORKDIR /app

COPY services/inventory-service/pom.xml .
COPY services/inventory-service/src ./src

RUN mvn -B -DskipTests package

ENTRYPOINT ["java", "-jar", "target/inventory-service-0.0.1-SNAPSHOT.jar"]