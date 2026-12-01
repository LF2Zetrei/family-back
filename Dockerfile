#Step 1 : build jar with maven
FROM maven:3.9-eclipse-temurin-25 AS builder
WORKDIR /app

# Copy the pom alone first so the dependency layer stays cached
# as long as pom.xml doesn't change.
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Then the sources, and build the jar (tests skipped).
COPY src ./src
RUN mvn package -DskipTests -B

#Step 2 : final image, only the JRE + the jar
FROM eclipse-temurin:25-jre
WORKDIR /app

# Dedicated user without a shell: if the app is compromised, the attacker
# is not root inside the container. Numeric ids so tools can check it's not 0.
RUN groupadd --system --gid 10001 app \
 && useradd --system --uid 10001 --gid app --no-create-home --shell /usr/sbin/nologin app

# The jar stays owned by root: the app can read it but not modify it.
COPY --from=builder /app/target/*.jar app.jar

USER 10001:10001

EXPOSE 8080
# The JVM reads the container memory limit (docker-compose.yaml). By default
# it only gives 25% of it to the heap; 70% leaves the rest for metaspace,
# threads and code cache.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-jar", "app.jar"]
