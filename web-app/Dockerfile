# ---------- Stage 1: build the Java server ----------
FROM eclipse-temurin:17-jdk AS build
WORKDIR /app
COPY src ./src
RUN mkdir out \
 && javac -d out src/studentmanagement/*.java \
 && printf "Main-Class: studentmanagement.Main\n" > manifest.txt \
 && jar cfm school-web.jar manifest.txt -C out .

# ---------- Stage 2: run it ----------
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/school-web.jar .
COPY web ./web
EXPOSE 8080
CMD ["java", "-jar", "school-web.jar"]
