Contributing
============

## Importing project

##### Setup in IntelliJ or Android Studio :

- Preferences → Plugins...
- Search and install `Lombok`
- File → Open...
- Open the `build.gradle` file
- Enable Auto-import
- Go to Preferences → Build, Execution, Deployment → Compiler → Annotation Processors
- Check Enable annotation processing


## Code style and project structure

The `.idea` folder has been committed. It should bring the appropriate code-style.  
Obviously, every modified file should be auto-formatted before any git push.  
No hook would reject a mis-formatted file for now... But if everything goes bananas, we may set it up.


## OpenAPI Generator

TMDB publishes the OpenAPI reference of its v3 API, the app calls it through a Java client generated from it, in `app/libs`.
To regenerate it, run this block from the project root, with Docker and a JDK 17 to 24 for the generated project's Gradle 8 wrapper.
If the download or the build fails, the block exits before touching `app/libs`, closing the terminal. The generated sources are deleted when the terminal closes:

```bash
VERSION="3.$(date +%Y%m%d)"
WORK="$(mktemp --directory)"

trap 'rm -rf "${WORK}"' EXIT
curl --fail --location --output "${WORK}/tmdb-api.json" https://developer.themoviedb.org/openapi/tmdb-api.json || exit 1

sudo docker run --rm --pull always --user "$(id -u):$(id -g)" --volume "${WORK}:/local" \
    docker.io/openapitools/openapi-generator-cli:latest-release generate \
    --input-spec /local/tmdb-api.json --output /local/tmdb-api --skip-validate-spec \
    --generator-name java --library okhttp \
    --artifact-id tmdb-api --artifact-version "${VERSION}" \
    --api-package org.themoviedb.api --model-package org.themoviedb.model --invoker-package org.themoviedb.client \
    --name-mappings _id=objectId \
    --global-property apiTests=false,modelTests=false \
    --additional-properties hideGenerationTimestamp=true,openApiNullable=false,dateLibrary=java8,disallowAdditionalPropertiesIfNotPresent=false,serializationLibrary=jackson,useJackson3=true,generateInsecureTlsHook=false

chmod +x "${WORK}/tmdb-api/gradlew"
"${WORK}/tmdb-api/gradlew" --project-dir "${WORK}/tmdb-api" --quiet --no-daemon jar

test -f "${WORK}/tmdb-api/build/libs/tmdb-api-${VERSION}.jar" || exit 1
rm --force app/libs/tmdb-api-*-android.jar
mv "${WORK}/tmdb-api/build/libs/tmdb-api-${VERSION}.jar" "app/libs/tmdb-api-${VERSION}-android.jar"
ln --symbolic --force "tmdb-api-${VERSION}-android.jar" app/libs/tmdb-api-android.jar
```

- `latest-release` is the newest stable generator, `latest` is a snapshot of its development branch.
- The `okhttp` library generates the client on OkHttp 5 and Jackson 3, as the app.
- `_id=objectId`: TV season details have both `_id` and `id`, which would generate the same Java field.
- `disallowAdditionalPropertiesIfNotPresent=false` keeps the fields missing from the reference instead of rejecting them,
  `append_to_response=release_dates` is read from there.
- `generateInsecureTlsHook=false` leaves out the trust-all TLS manager lint flags.
- TMDB doesn't version the reference itself: its `info.version` is the API major version, `3`, the jar version appends the download date to it.

`TmdbService` calls TMDB through the jar's `DefaultApi`, and `TmdbMapper` maps its models onto the app's `Movie` and `Show`.
`app/build.gradle` depends on the `app/libs/tmdb-api-android.jar` symlink, the block points it at the new jar.
A jar file dependency doesn't bring its own dependencies: `app/build.gradle` declares OkHttp's `logging-interceptor` next to it.
`TmdbClientTest` runs the client against a `MockWebServer`.

The client authenticates with a v4 API read access token, from https://www.themoviedb.org/settings/api.
The build reads it as `TMDB_READ_ACCESS_TOKEN` from `apikey.properties`, and users can set their own in the Settings.


## Unit tests

`TODO`


## Integration tests

`TODO`
