FROM eclipse-temurin:21.0.12.1_1-jdk-noble AS build

ARG REVISION=1.0.0
ARG BUILD_COMMIT=unknown

WORKDIR /build

COPY src/ src/
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./

RUN ./mvnw -q clean package -DskipTests \
        -Drevision=${REVISION} \
        -Dbuild.commit=${BUILD_COMMIT}

FROM eclipse-temurin:21.0.12.1_1-jre-noble
WORKDIR /app
COPY --from=build /build/target/*.jar app.jar
USER ubuntu
ENTRYPOINT ["java", "-jar", "app.jar"]
