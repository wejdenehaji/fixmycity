FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -q -B -DskipTests package

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /build/target/app.jar app.jar
EXPOSE 8082
ENV JAVA_OPTS="-Xmx300m"
ENTRYPOINT ["sh","-c","java $JAVA_OPTS -jar /app/app.jar"]
