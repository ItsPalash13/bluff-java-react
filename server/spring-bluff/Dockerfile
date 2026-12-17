# Build
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -q -DskipTests dependency:go-offline
COPY src ./src
RUN ./mvnw -q -DskipTests package && \
    cp target/spring-bluff-*.jar /app/app.jar

# Run
FROM eclipse-temurin:25-jre
WORKDIR /app
RUN mkdir -p /data
COPY --from=build /app/app.jar /app/app.jar
ENV SPRING_PROFILES_ACTIVE=sqlite \
    SERVER_ADDRESS=0.0.0.0 \
    BLUFF_BIND_ALL=true \
    SPRING_DATASOURCE_URL=jdbc:sqlite:/data/bluff.db \
    BLUFF_CORS_ALLOWED_ORIGIN_PATTERNS=http://localhost:5173,http://127.0.0.1:5173,https://*.vercel.app,https://* \
    SERVER_SERVLET_SESSION_COOKIE_SAME_SITE=none \
    SERVER_SERVLET_SESSION_COOKIE_SECURE=true
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java -jar /app/app.jar --server.port=${PORT:-8080}"]
