#!/usr/bin/env bash
#
# Waiting For Moranis
# Copyright (C) 2020-2026
#
# This program is free software: you can redistribute it and/or modify
# it under the terms of the GNU Affero General Public License as published by
# the Free Software Foundation, version 3.
#
# This program is distributed in the hope that it will be useful,
# but WITHOUT ANY WARRANTY; without even the implied warranty of
# MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
# GNU Affero General Public License for more details.
#
# You should have received a copy of the GNU Affero General Public License
# along with this program. If not, see <http://www.gnu.org/licenses/>.
#
# SPDX-License-Identifier: AGPL-3.0-only
#

set -euo pipefail

readonly GENERATOR_IMAGE="openapitools/openapi-generator-cli:latest-release"

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
readonly ROOT
readonly WORK="${ROOT}/build/openapi"
readonly OUT="${WORK}/tmdb-api"

die() {
  echo "error: $*" >&2
  exit 1
}

[[ $# -eq 1 ]] || die "usage: scripts/tmdb-api.sh <tmdb-api.json>"
spec="$(realpath "$1")"
[[ -s "${spec}" ]] || die "${1} is missing or empty"
jq --exit-status '(.openapi | startswith("3.")) and (.paths | length > 0)' "${spec}" >/dev/null || die "${1} is not an OpenAPI 3 document"

okhttp="$(sed -n 's/^okhttp *= *"\(.*\)"/\1/p' "${ROOT}/gradle/libs.versions.toml")"
jackson="$(sed -n 's/^jackson *= *"\(.*\)"/\1/p' "${ROOT}/gradle/libs.versions.toml")"
version="$(jq --raw-output '.info.version' "${spec}").$(date --utc --reference "${spec}" +%Y%m%d)"

rm -rf "${OUT}"
mkdir -p "${OUT}"
trap 'rm -rf "${OUT}"' EXIT
# The image's entrypoint is the generator itself, the user mapping keeps the generated files ours.
${DOCKER:-docker} run --rm --pull always \
  --user "$(id -u):$(id -g)" \
  --volume "${spec}:/spec/tmdb-api.json:ro" \
  --volume "${OUT}:/out" \
  "${GENERATOR_IMAGE}" generate \
  --input-spec /spec/tmdb-api.json \
  --generator-name java \
  --library okhttp \
  --output /out \
  --skip-validate-spec \
  --api-package org.themoviedb.api \
  --model-package org.themoviedb.model \
  --invoker-package org.themoviedb.client \
  --name-mappings _id=objectId \
  --global-property apiTests=false,modelTests=false \
  --additional-properties "hideGenerationTimestamp=true,openApiNullable=false,dateLibrary=java8,disallowAdditionalPropertiesIfNotPresent=false,serializationLibrary=jackson,useJackson3=true,generateInsecureTlsHook=false" \
  2>&1 | grep --extended-regexp ' (WARN|ERROR) ' || true
[[ -d "${OUT}/src/main/java" ]] || die "OpenAPI Generator produced no sources"

# The generated Gradle build is outdated, replaced by this one.
cat >"${OUT}/settings.gradle" <<'EOF'
dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

rootProject.name = 'tmdb-api'
EOF

cat >"${OUT}/build.gradle" <<EOF
plugins {
    id 'java-library'
}

tasks.withType(JavaCompile).configureEach {
    options.release = 17
    options.encoding = 'UTF-8'
}

tasks.named('jar') {
    archiveFileName = 'tmdb-api-${version}-android.jar'
}

dependencies {
    api 'com.squareup.okhttp3:okhttp:${okhttp}'
    api platform('tools.jackson:jackson-bom:${jackson}')
    api 'tools.jackson.core:jackson-databind'
    api 'com.fasterxml.jackson.core:jackson-annotations'
    implementation 'com.squareup.okhttp3:logging-interceptor:${okhttp}'
    compileOnly 'com.google.code.findbugs:jsr305:3.0.2'
    compileOnly 'jakarta.annotation:jakarta.annotation-api:1.3.5'
}
EOF

"${ROOT}/gradlew" --project-dir "${OUT}" --quiet jar
rm -f "${ROOT}"/app/libs/tmdb-api-*-android.jar
mkdir -p "${ROOT}/app/libs"
cp "${OUT}/build/libs/tmdb-api-${version}-android.jar" "${ROOT}/app/libs/"
echo "Built app/libs/tmdb-api-${version}-android.jar"
