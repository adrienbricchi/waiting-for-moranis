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

TMDB publishes the OpenAPI reference of its v3 API, the app calls it through a Java client generated from it, in `app/libs`:

```bash
mkdir --parents build/openapi
curl --output build/openapi/tmdb-api.json --location https://developer.themoviedb.org/openapi/tmdb-api.json
scripts/tmdb-api.sh build/openapi/tmdb-api.json
```

The script needs `jq`, a JDK and Docker. Prefix it with `DOCKER="sudo docker"` where Docker needs root.  
It runs the official `openapitools/openapi-generator-cli:latest-release` image, with the `java` generator's `okhttp` library,
on OkHttp and Jackson 3, at the versions of `gradle/libs.versions.toml`.
It then builds `app/libs/tmdb-api-<version>-android.jar`, in the `org.themoviedb` packages, and deletes the generated sources.

TMDB doesn't version the reference itself: its `info.version` is the API major version, `3`.
The jar version appends the reference file's date to it, e.g. `tmdb-api-3.20261209-android.jar`.
After a new download, remove the previous jar from git along with adding the new one.

`TmdbService` calls TMDB through the jar's `DefaultApi`, and `TmdbMapper` maps its models onto the app's `Movie` and `Show`.
A jar file dependency doesn't bring its own dependencies: `app/build.gradle` declares OkHttp's `logging-interceptor` next to it.
`TmdbClientTest` runs the client against a `MockWebServer`.

The client authenticates with a v4 API read access token, from https://www.themoviedb.org/settings/api.
The build reads it as `TMDB_READ_ACCESS_TOKEN` from `apikey.properties`, and users can set their own in the Settings.
Unknown JSON fields land in each model's additional properties: `append_to_response=release_dates` is read from there.


## Unit tests

`TODO`


## Integration tests

`TODO`
