FROM maven:3.10-eclipse-temurin-25
WORKDIR /app

COPY services/order-service/pom.xml .
COPY services/order-service/src ./src

RUN mvn -B -DskipTests package

ENTRYPOINT [ "java", "-jar", "target/order-service-0.0.1-SNAPSHOT.jar" ]