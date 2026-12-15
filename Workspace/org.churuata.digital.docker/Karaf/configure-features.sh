#!/bin/sh
set -eu

# Configure Maven authentication for Nexus
MAVEN_CONFIG="/opt/apache-karaf/etc/org.ops4j.pax.url.mvn.cfg"
MAVEN_SETTINGS="/opt/apache-karaf/etc/condast-maven-settings.xml"

# Validate the Maven resolver configuration
if [ ! -f "$MAVEN_CONFIG" ]; then
    echo "Maven resolver configuration not found" >&2
    exit 1
fi

# Configure external Maven settings
sed -i \
    "s|^#org.ops4j.pax.url.mvn.settings=.*|org.ops4j.pax.url.mvn.settings=$MAVEN_SETTINGS|" \
    "$MAVEN_CONFIG"

echo "Karaf Maven settings configured."


# Configure Condast Nexus repositories
NEXUS_URL="http://condast-nexus:8081"

SNAPSHOTS="${NEXUS_URL}/repository/maven-snapshots/@id=cloud-snapshots@snapshots@noreleases@snapshotsUpdate=always"
RELEASES="${NEXUS_URL}/repository/maven-releases/@id=cloud-releases"

# Append a repository to Karaf's existing Maven repository list
add_maven_repository() {
    repository="$1"

    # Avoid duplicate entries
    if grep -Fq "$repository" "$MAVEN_CONFIG"; then
        echo "Repository already configured: $repository"
        return
    fi

    # Preserve existing repositories
    awk -v entry="$repository" '
        BEGIN { active = 0; found = 0 }

        /^org\.ops4j\.pax\.url\.mvn\.repositories[[:space:]]*=/ {
            active = 1
            found = 1
        }

        active && $0 !~ /\\[[:space:]]*$/ {
            print $0 ", \\"
            print "    " entry
            active = 0
            next
        }

        { print }

        END {
            if (!found) {
                print "Maven repositories property not found" > "/dev/stderr"
                exit 1
            }
        }
    ' "$MAVEN_CONFIG" > "$MAVEN_CONFIG.tmp" || {
        rm -f "$MAVEN_CONFIG.tmp"
        exit 1
    }

    mv "$MAVEN_CONFIG.tmp" "$MAVEN_CONFIG"
    echo "Repository configured: $repository"
}

# Update existing snapshot repository configuration
sed -i \
    's|@id=cloud-snapshots@snapshots@noreleases\(@snapshotsUpdate=[^,[:space:]\\]*\)\{0,1\}|@id=cloud-snapshots@snapshots@noreleases@snapshotsUpdate=always|g' \
    "$MAVEN_CONFIG"
    
add_maven_repository "$SNAPSHOTS"
add_maven_repository "$RELEASES"

echo "Condast Nexus Maven repositories configured."