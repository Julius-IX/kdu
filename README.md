# kdu

**Kotlin Disk Usage**

A small `du`-style tool written in Kotlin.

---

kdu does the same basic job as `du`: it tells you how much disk space things take up. It is much less powerful than the real thing. This is a personal project I wrote purely to practice and learn Kotlin, so don't expect it to replace `du` anywhere.

## JVM version

> [!WARNING]
> kdu is built against **JVM 21**. If your system has an older JVM, it won't run.

Most Linux distros still default to JVM 17, so you have two options:

| Option                  | What to do                                                                      |
| ----------------------- | ------------------------------------------------------------------------------- |
| Upgrade your system JVM | Install JDK 21 or newer                                                         |
| Build it yourself       | Set the target JVM to 17 in the Gradle config (see [Building](#building)) and build from source |

## Building

It's the normal Gradle workflow:

```
git clone https://github.com/Julius-IX/kdu
cd kdu
./gradlew build
```

To target JVM 17 instead, change the JVM target in `app/build.gradle.kts` (for example `jvmToolchain(17)`) before running the build.
