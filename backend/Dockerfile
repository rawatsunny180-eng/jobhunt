# Stage 1: run the tests and build the jar.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q package

# Stage 2: a small image with only Java and the jar. Secrets come from docker-compose at run time.
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8090
# Memory limits so the JVM fits in Render's free 512 MB: 300 MB heap, capped class metadata,
# smaller thread stacks, and the Serial GC (lowest memory overhead). Override JAVA_OPTS on Render if needed.
ENV JAVA_OPTS="-Xmx300m -XX:MaxMetaspaceSize=128m -Xss512k -XX:+UseSerialGC -XX:TieredStopAtLevel=1"
# "sh -c" so $JAVA_OPTS is expanded; "exec" makes java the main process so it receives stop signals.
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
