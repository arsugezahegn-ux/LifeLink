FROM eclipse-temurin:26-jdk AS build

RUN apt-get update && apt-get install -y maven

WORKDIR /app

COPY pom.xml .
COPY src ./src

RUN mvn clean package -DskipTests

FROM eclipse-temurin:26-jdk

RUN apt-get update && apt-get install -y curl

WORKDIR /usr/local/tomcat

RUN curl -fsSL https://dlcdn.apache.org/tomcat/tomcat-11/v11.0.30/bin/apache-tomcat-11.0.30.tar.gz -o tomcat.tar.gz \
    && tar -xzf tomcat.tar.gz --strip-components=1 \
    && rm tomcat.tar.gz

RUN rm -rf webapps/*

COPY --from=build /app/target/LifeLink.war webapps/ROOT.war

EXPOSE 8080

CMD ["catalina.sh", "run"]
