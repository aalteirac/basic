# The jar runs on any CPU, so build it once natively even for multi-platform images.
FROM --platform=$BUILDPLATFORM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src src
# Tests run with ./mvnw verify; the image build only packages the app.
RUN mvn -B -q package -DskipTests -Dassembly.skipAssembly=true

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S app && adduser -S -u 10001 -G app app
WORKDIR /app
RUN mkdir data && chown app:app data
COPY --from=build /build/target/picture-service.jar .
USER app
# Inside a container the app must listen on all interfaces; compose.yaml limits who can reach it.
ENV SERVER_ADDRESS=0.0.0.0
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=3s --start-period=30s \
    CMD wget -q -O /dev/null http://127.0.0.1:8080/actuator/health || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "picture-service.jar"]
