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

readonly SPEC_URL="https://developer.themoviedb.org/openapi/tmdb-api.json"
readonly GENERATOR_VERSION="7.28.0"
readonly GENERATOR_URL="https://repo1.maven.org/maven2/org/openapitools/openapi-generator-cli/${GENERATOR_VERSION}/openapi-generator-cli-${GENERATOR_VERSION}.jar"
readonly BASE_PACKAGE="org.themoviedb"

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
readonly ROOT
readonly WORK="${ROOT}/build/openapi"
readonly SPEC="${WORK}/tmdb-api.json"
readonly GENERATOR_JAR="${WORK}/openapi-generator-cli-${GENERATOR_VERSION}.jar"
readonly OUT="${WORK}/tmdb-api"
readonly LIBS="${ROOT}/app/libs"

usage() {
  cat <<EOF
Usage: scripts/tmdb-api.sh [--refresh]

Downloads the TMDB OpenAPI reference, generates its Java client, and builds app/libs/tmdb-api-<version>-android.jar.

  --refresh  Download the reference again if TMDB changed it since the local copy.
EOF
}

die() {
  echo "error: $*" >&2
  exit 1
}

refresh=false
while [[ $# -gt 0 ]]; do
  case "$1" in
    --refresh) refresh=true ;;
    -h | --help) usage; exit 0 ;;
    *) usage >&2; exit 2 ;;
  esac
  shift
done

for tool in curl jq java sha1sum; do
  command -v "${tool}" >/dev/null || die "${tool} is required"
done

mkdir -p "${WORK}"
tmp_files=()
trap 'rm -f "${tmp_files[@]}"' EXIT

# The local copy keeps the server's Last-Modified date as its mtime, it drives If-Modified-Since and the library version.
download_spec() {
  if [[ -s "${SPEC}" && "${refresh}" == false ]]; then
    echo "Reusing ${SPEC#"${ROOT}/"}, pass --refresh to check for a newer one"
    return
  fi
  local tmp
  tmp="$(mktemp "${WORK}/tmdb-api.XXXXXX")"
  tmp_files+=("${tmp}")
  local condition=()
  [[ -s "${SPEC}" ]] && condition=(--time-cond "${SPEC}")
  echo "Downloading ${SPEC_URL}"
  curl --fail --silent --show-error --location --retry 3 --remote-time "${condition[@]}" --output "${tmp}" "${SPEC_URL}"
  if [[ ! -s "${tmp}" ]]; then
    echo "TMDB reference unchanged since $(date --reference "${SPEC}" +%F)"
    return
  fi
  jq --exit-status '(.openapi | startswith("3.")) and (.paths | length > 0)' "${tmp}" >/dev/null \
    || die "${SPEC_URL} is not an OpenAPI 3 document, the previous copy is kept"
  mv "${tmp}" "${SPEC}"
}

download_generator() {
  [[ -s "${GENERATOR_JAR}" ]] && return
  local tmp expected
  tmp="$(mktemp "${WORK}/generator.XXXXXX")"
  tmp_files+=("${tmp}")
  echo "Downloading OpenAPI Generator ${GENERATOR_VERSION}"
  curl --fail --silent --show-error --location --retry 3 --output "${tmp}" "${GENERATOR_URL}"
  expected="$(curl --fail --silent --show-error --location "${GENERATOR_URL}.sha1")"
  echo "${expected}  ${tmp}" | sha1sum --check --status || die "OpenAPI Generator checksum mismatch"
  mv "${tmp}" "${GENERATOR_JAR}"
}

generate() {
  rm -rf "${OUT}"
  mkdir -p "${OUT}"
  # The generated Gradle and Maven builds are outdated, write_build replaces them.
  cat >"${OUT}/.openapi-generator-ignore" <<'EOF'
build.gradle
build.sbt
settings.gradle
gradle.properties
gradle/**
gradlew
gradlew.bat
pom.xml
git_push.sh
.travis.yml
.github/**
api/**
src/main/AndroidManifest.xml
EOF
  java -jar "${GENERATOR_JAR}" generate \
    --input-spec "${SPEC}" \
    --generator-name java \
    --library okhttp-gson \
    --output "${OUT}" \
    --skip-validate-spec \
    --api-package "${BASE_PACKAGE}.api" \
    --model-package "${BASE_PACKAGE}.model" \
    --invoker-package "${BASE_PACKAGE}.client" \
    --name-mappings _id=objectId \
    --global-property apiTests=false,modelTests=false \
    --additional-properties "hideGenerationTimestamp=true,openApiNullable=false,dateLibrary=java8,disallowAdditionalPropertiesIfNotPresent=false" \
    2>&1 | grep --extended-regexp ' (WARN|ERROR) ' || true
  [[ -d "${OUT}/src/main/java" ]] || die "OpenAPI Generator produced no sources"
}

write_build() {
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

version = '${version}'

tasks.withType(JavaCompile).configureEach {
    options.release = 11
    options.encoding = 'UTF-8'
}

tasks.named('jar') {
    archiveFileName = "tmdb-api-\${version}-android.jar"
}

dependencies {
    api 'com.squareup.okhttp3:okhttp:4.12.0'
    api 'com.google.code.gson:gson:2.13.2'
    implementation 'com.squareup.okhttp3:logging-interceptor:4.12.0'
    implementation 'io.gsonfire:gson-fire:1.9.0'
    compileOnly 'com.google.code.findbugs:jsr305:3.0.2'
    compileOnly 'jakarta.annotation:jakarta.annotation-api:1.3.5'
}
EOF
}

build() {
  "${ROOT}/gradlew" --project-dir "${OUT}" --quiet jar
  mkdir -p "${LIBS}"
  rm -f "${LIBS}"/tmdb-api-*-android.jar
  cp "${OUT}/build/libs/tmdb-api-${version}-android.jar" "${LIBS}/"
  echo "Built app/libs/tmdb-api-${version}-android.jar"
}

download_spec
download_generator
version="$(jq --raw-output '.info.version' "${SPEC}").$(date --utc --reference "${SPEC}" +%Y%m%d)"
generate
write_build
build
