FROM maven:3.8.6-openjdk-8-slim AS builder
WORKDIR /app
COPY pom.xml .
COPY mvnw .
COPY .mvn .mvn
COPY backend/pom.xml backend/
COPY matchingsystem/pom.xml matchingsystem/
RUN mvn dependency:go-offline -B
COPY matchingsystem/src matchingsystem/src
RUN mvn clean package -pl matchingsystem -am -DskipTests -B

FROM openjdk:8-jre-slim
WORKDIR /app
RUN apt-get update && apt-get install -y --no-install-recommends \
    tzdata \
    && rm -rf /var/lib/apt/lists/* \
    && ln -sf /usr/share/zoneinfo/Asia/Shanghai /etc/localtime \
    && echo "Asia/Shanghai" > /etc/timezone
COPY --from=builder /app/matchingsystem/target/*.jar app.jar
EXPOSE 4001
ENV JAVA_OPTS="-Xms128m -Xmx256m"
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -Djava.security.egd=file:/dev/./urandom -jar app.jar"]
