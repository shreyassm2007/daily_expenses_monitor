FROM eclipse-temurin:21-jdk-alpine

WORKDIR /app

# Copy source code, MySQL Connector/J driver, and static frontend
COPY src ./src
COPY lib ./lib
COPY frontend ./frontend
COPY database ./database

# Compile Core Java backend with JDK 21
RUN mkdir -p out && find src -name "*.java" > sources.txt && javac -d out -cp "lib/*" @sources.txt && rm sources.txt

EXPOSE 8080

CMD ["java", "-cp", "out:lib/*", "main.Main"]
