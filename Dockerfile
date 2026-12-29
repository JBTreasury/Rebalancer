# Build: compiles the app and the dashboard. CI has already run the tests.
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app
# Node, which builds the dashboard, needs this library
RUN apt-get update && apt-get install -y --no-install-recommends libatomic1 && rm -rf /var/lib/apt/lists/*
COPY .mvn .mvn
COPY mvnw pom.xml ./
# In its own layer, so libraries are downloaded again only when pom.xml changes
RUN sh ./mvnw -B -ntp dependency:resolve dependency:resolve-plugins -q
COPY src src
COPY frontend frontend
RUN sh ./mvnw -B -ntp package -DskipTests

# Run: only Java and the finished jar
FROM eclipse-temurin:25-jre
WORKDIR /app
RUN useradd --system rebalancer
USER rebalancer
COPY --from=build /app/target/rebalancer-*.jar app.jar
# Sized for a 512 MB instance: Java also needs memory outside the heap
ENV JAVA_TOOL_OPTIONS="-Xmx256m -XX:MaxMetaspaceSize=160m -XX:ReservedCodeCacheSize=48m -Xss512k -XX:+UseSerialGC -XX:+ExitOnOutOfMemoryError"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
