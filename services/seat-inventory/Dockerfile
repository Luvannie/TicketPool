FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /src
COPY pom.xml .
COPY libs/messaging/pom.xml libs/messaging/pom.xml
COPY services/gateway/pom.xml services/gateway/pom.xml
COPY services/event-catalog/pom.xml services/event-catalog/pom.xml
COPY services/seat-inventory/pom.xml services/seat-inventory/pom.xml
COPY services/payment/pom.xml services/payment/pom.xml
COPY services/booking/pom.xml services/booking/pom.xml
COPY services/realtime/pom.xml services/realtime/pom.xml
COPY services/notification/pom.xml services/notification/pom.xml
COPY libs/messaging libs/messaging
COPY services/seat-inventory services/seat-inventory
RUN mvn -q -B -pl services/seat-inventory -am package -DskipTests

FROM eclipse-temurin:25-jre
RUN apt-get update && apt-get -y upgrade && rm -rf /var/lib/apt/lists/* /usr/bin/pebble \
 && useradd --system --uid 10001 app
USER app
WORKDIR /app
COPY --from=build /src/services/seat-inventory/target/seat-inventory-*.jar app.jar
ENV JAVA_OPTS="-XX:+UseZGC -XX:+UseCompactObjectHeaders -XX:MaxRAMPercentage=75"
EXPOSE 8082
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
