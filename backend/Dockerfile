FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /build

# 先复制 pom.xml，用于缓存 Maven 依赖层。
# 只要 pom.xml 不变，后续改 Java 代码时，这一层一般可以复用。
COPY pom.xml .

RUN mvn -DskipTests dependency:go-offline

# 再复制源码。
# 以后频繁改 src 下的 Java 文件时，只会从这里开始重新编译。
COPY src ./src

RUN mvn -DskipTests package

FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /build/target/*.jar /app/app.jar

EXPOSE 4000

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
