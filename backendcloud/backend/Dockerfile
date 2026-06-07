FROM maven:3.8.6-openjdk-8-slim AS builder
WORKDIR /app
COPY pom.xml .
COPY mvnw .
COPY .mvn .mvn
COPY backend/pom.xml backend/
COPY matchingsystem/pom.xml matchingsystem/
RUN mvn dependency:go-offline -B
COPY backend/src backend/src
RUN mvn clean package -pl backend -am -DskipTests -B

FROM openjdk:8-jre-slim
WORKDIR /app
RUN apt-get update && apt-get install -y --no-install-recommends \
    tzdata \
    && rm -rf /var/lib/apt/lists/* \
    && ln -sf /usr/share/zoneinfo/Asia/Shanghai /etc/localtime \
    && echo "Asia/Shanghai" > /etc/timezone
COPY --from=builder /app/backend/target/*.jar app.jar
EXPOSE 4000
ENV JAVA_OPTS="-Xms256m -Xmx512m"
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -Djava.security.egd=file:/dev/./urandom -jar app.jar"]
