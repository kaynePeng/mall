# 多阶段构建：Maven 只编译一次，产出两个单服务镜像（容器即服务，起哪个镜像就是哪个服务）
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY . .
# 首次构建要下载全部 Maven 依赖（国内网络约 3-6 分钟）；把本地仓库挂成 cache，改代码重建只剩编译
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -DskipTests package

FROM eclipse-temurin:21-jre-jammy AS mall-server
WORKDIR /app
# 容器不设内存上限，堆用绝对值定死，避免百分比按宿主机内存放大
ENV TZ=Asia/Shanghai \
    JAVA_OPTS="-Xmx768m"
COPY --from=build /build/mall-server/target/mall-server.jar /app/mall-server.jar
EXPOSE 8080
# exec 让 java 顶替 sh 成为 PID 1，docker stop 的 SIGTERM 才到得了 JVM
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/mall-server.jar"]

FROM eclipse-temurin:21-jre-jammy AS mall-admin-server
WORKDIR /app
ENV TZ=Asia/Shanghai \
    JAVA_OPTS="-Xmx384m"
COPY --from=build /build/mall-admin-server/target/mall-admin-server.jar /app/mall-admin-server.jar
EXPOSE 8081
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/mall-admin-server.jar"]