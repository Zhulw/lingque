FROM maven:3.9.12-eclipse-temurin-21 AS build

WORKDIR /build

# 先复制 pom.xml 与阿里云 Maven 镜像配置（加速依赖下载）。
# 使用 BuildKit cache 持久化 /root/.m2，避免每次构建都重新下载 Maven 依赖。
COPY pom.xml .
COPY mvn-settings.xml .

RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -s mvn-settings.xml -DskipTests dependency:go-offline

# 再复制源码。
COPY src ./src
COPY docker/HealthCheck.java /build/HealthCheck.java

RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -s mvn-settings.xml -DskipTests package \
    && javac -d /build/health /build/HealthCheck.java

FROM eclipse-temurin:21.0.11_10-jre

# 安装 PDF 中文渲染字体。健康检查直接使用镜像自带的 Java 运行时。
# 放在 COPY jar 之前：jar 层每次构建都会变化，若字体安装在其后会导致字体层缓存失效并重复下载。
RUN apt-get -o Acquire::ForceIPv4=true -o Acquire::Retries=3 \
        -o Acquire::http::Timeout=30 -o Acquire::https::Timeout=30 update \
    && apt-get -o Acquire::ForceIPv4=true -o Acquire::Retries=3 \
        -o Acquire::http::Timeout=30 -o Acquire::https::Timeout=30 \
        install -y --no-install-recommends fonts-noto-cjk \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app

COPY --from=build /build/target/*.jar /app/app.jar
COPY --from=build /build/health/HealthCheck.class /app/HealthCheck.class

EXPOSE 4000

HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
    CMD java -cp /app HealthCheck

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
