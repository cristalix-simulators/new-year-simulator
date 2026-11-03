FROM eclipse-temurin:25-jre-alpine AS runtime

ARG MODULE
ARG MOD

RUN apk add --no-cache libgcc

WORKDIR /server
COPY docker/plugin/entrypoint.sh entrypoint.sh
COPY docker/plugin/jvm.options jvm.options
COPY libs/diamondpaper-*.jar paper.jar
COPY libs/bukkit-api-*.jar ./plugins/CoreAPI.jar
COPY ${MODULE}/server-config/ ./
COPY ${MODULE}/build/libs/ /plugin/dist/
# build/libs may also hold *-thin.jar / *-sources.jar, neither of which is deployable,
# so select the single real jar and fail loudly otherwise.
RUN set -eux; \
    rm -f /plugin/dist/*-thin.jar /plugin/dist/*-sources.jar; \
    count=$(find /plugin/dist -maxdepth 1 -name '*.jar' | wc -l); \
    if [ "$count" -ne 1 ]; then \
        echo "expected exactly 1 plugin jar in /plugin/dist, found $count" >&2; \
        find /plugin/dist -maxdepth 1 -name '*.jar' >&2; \
        exit 1; \
    fi; \
    mv /plugin/dist/*.jar /server/plugins/app-plugin.jar; \
    rmdir /plugin/dist /plugin
COPY ${MOD}/build/libs/${MOD}-bundle-*.jar ./mods/Simulator-mod.jar

RUN chmod +x entrypoint.sh

ENTRYPOINT ["./entrypoint.sh"]
