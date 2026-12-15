FROM apache/karaf:4.4.12

# Use Java 21 for the Karaf runtime
COPY --from=eclipse-temurin:21-jdk /opt/java/openjdk /opt/java21

ENV JAVA_HOME=/opt/java21
ENV PATH="/opt/java21/bin:${PATH}"

LABEL maintainer="Condast"

#Selecting equinox as the OSGI container
RUN grep -q '^karaf.framework=felix$' \
      /opt/apache-karaf/etc/config.properties && \
      sed -i 's/^karaf.framework=felix$/karaf.framework=equinox/' \
      /opt/apache-karaf/etc/config.properties

# Configure Karaf features
COPY configure-features.sh /tmp/configure-features.sh
COPY keys.properties /opt/apache-karaf/etc/keys.properties

# Normalize Windows line endings before execution
RUN sed -i 's/\r$//' /tmp/configure-features.sh && \
    sh /tmp/configure-features.sh && \
    rm /tmp/configure-features.sh