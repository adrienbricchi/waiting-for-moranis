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

TMDB publishes the OpenAPI reference of its v3 API at https://developer.themoviedb.org/openapi/tmdb-api.json.  
`scripts/tmdb-api.sh` turns it into a local Java client library, usable on Android:

```bash
scripts/tmdb-api.sh            # reuse the local reference
scripts/tmdb-api.sh --refresh  # download it again if TMDB changed it
```

It needs `curl`, `jq` and a JDK, and:

- Downloads the reference to `build/openapi/tmdb-api.json`, once.
  With `--refresh`, it only downloads it again if TMDB changed it since (`If-Modified-Since`),
  and keeps the previous copy when the download isn't an OpenAPI 3 document.
- Downloads OpenAPI Generator from Maven Central, and checks its SHA-1.
- Generates the `java` client with the `okhttp-gson` library, in the `org.themoviedb` packages.
- Builds `app/libs/tmdb-api-<version>-android.jar`, Java 11 bytecode, with the project's Gradle wrapper.

TMDB doesn't version the reference itself: its `info.version` is the API major version, `3`.
The library version appends the reference's `Last-Modified` date to it, e.g. `tmdb-api-3.20260323-android.jar`.

`TmdbService` calls TMDB through the jar's `DefaultApi`, and `TmdbMapper` maps its models onto the app's `Movie` and `Show`.
A jar file dependency doesn't bring its own dependencies, so `app/build.gradle` declares them next to it:
OkHttp's `logging-interceptor`, Gson and Gson Fire.

The generated client is built against OkHttp 4, and runs on the app's OkHttp 5: `TmdbClientTest` checks it against a `MockWebServer`.
The client authenticates with a v4 API read access token, from https://www.themoviedb.org/settings/api.
The build reads it as `TMDB_READ_ACCESS_TOKEN` from `apikey.properties`, and users can set their own in the Settings.
Unknown JSON fields land in each model's additional properties: `append_to_response=release_dates` is read from there.

After a `--refresh` that changed the version, remove the previous jar from git along with adding the new one.


## Unit tests

`TODO`


## Integration tests

`TODO`
