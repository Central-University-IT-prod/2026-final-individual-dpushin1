FROM gradle:9.3.1-jdk25 AS build
WORKDIR /app
COPY . .
RUN gradle bootJar --no-daemon

FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
RUN apk add --no-cache curl
COPY --from=build /app/build/libs/*SNAPSHOT.jar app.jar
ENV SERVER_PORT=80
EXPOSE 80
CMD ["java", "-jar", "app.jar"]
