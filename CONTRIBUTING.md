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

A jar file dependency doesn't bring its own dependencies, so the app declares them next to it:

```groovy
implementation fileTree(dir: 'libs', include: ['tmdb-api-*-android.jar'])
implementation 'com.squareup.okhttp3:logging-interceptor:4.12.0'
implementation 'com.google.code.gson:gson:2.13.2'
implementation 'io.gsonfire:gson-fire:1.9.0'
```

The generated client targets OkHttp 4: it uses OkHttp internals that may break with the OkHttp 5 the app is on.


## Unit tests

`TODO`


## Integration tests

`TODO`
