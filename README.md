# StringBinder

Automatically encrypts strings in an Android APK.

## Build & Publish

```bash
./gradlew :string-binder:clean :string-binder:build
```

```bash
./gradlew :string-binder:publishToMavenLocal
```

## Usage

### 1. Add the dependency

**Root `build.gradle`:**
```groovy
buildscript {
    repositories {
        mavenLocal()
    }
    dependencies {
        classpath 'io.github.lapdv3012:stringbinder:1.0.0'
    }
}
```

### 2. Apply the plugin

**App `build.gradle`:**
```groovy
plugins {
    id 'com.android.application'
    id 'stringbinder'
}

import io.github.lapdv3012.stringbinder.plugin.kg.RandomKeyGenerator
import io.github.lapdv3012.stringbinder.plugin.StringBinderMode

stringbinder {
    enable = true
    kg = new RandomKeyGenerator(18)
    mode = StringBinderMode.bytes
    implementation = 'io.github.lapdv3012.stringbinder.aeshardened.StringBinderImpl'
}
```

## Encryption algorithms

| Implementation | Security | Description |
|---------------|----------|--------|
| `aeshardened.StringBinderImpl` | ⭐⭐⭐⭐⭐ | AES + SHA-256 + Shuffle + Base64 + XOR (5 layers) |
| `aes.StringBinderImpl` | ⭐⭐⭐⭐ | AES-CBC with a random IV |
| `rc4.StringBinderImpl` | ⭐⭐⭐ | RC4 stream cipher |
| `base64xor.StringBinderImpl` | ⭐⭐ | XOR + rotation + Base64 |
| `xor.StringBinderImpl` | ⭐ | Simple XOR (fastest) |

## Configuration

```groovy
stringbinder {
    enable = true                    // Enable/disable the plugin
    kg = new RandomKeyGenerator(18)  // Key generator (18 characters)
    mode = StringBinderMode.bytes    // Encryption mode
    implementation = '...'           // Algorithm
    debug = false                    // Debug mode (for the plugin)
    debugLog = false                 // Enable detailed logging during transform

    // Only encrypt specific packages (optional)
    binderPackages = ['com.example.app']

    // Exclude specific packages or classes (optional)
    // Supports: package prefix, exact class name, inner classes
    excludePackages = [
        'com.example.library',                           // Exclude the whole package
        'com.example.app.ui.NetworkDialog'               // Exclude a specific class
    ]
}
```

## Excluding a class

```java
import io.github.lapdv3012.stringbinder.annotation.StringBinderIgnore;

@StringBinderIgnore
public class MyClass {
    String apiKey = "sk_1234"; // Not encrypted
}
```

## Debug and logs

When `debugLog = true` is enabled, the plugin writes 3 log files to `build/outputs/logs/`:

### 1. `stringbinder-summary.txt` — class overview
```
================================================================================
StringBinder Transformation Summary
================================================================================

📋 EXCLUDED CLASSES (15 total)
--------------------------------------------------------------------------------
  ✗ com.mobile.me.BuildConfig (whitelisted/excluded)
  ✗ com.mobile.me.ui.NetworkDialog (whitelisted/excluded)
  ✗ kotlin.jvm.internal.Intrinsics (whitelisted/excluded)

🔒 ENCRYPTED CLASSES (89 total)
--------------------------------------------------------------------------------
  ✓ com.mobile.me.data.api.ApiService
  ✓ com.mobile.me.data.repository.UserRepository
  ✓ com.mobile.me.utils.StringHelper
================================================================================
```

### 2. `stringbinder-{variant}.txt` — detailed debug log
Records the transformation process in real time:
```
[StringBinder] === StringBinder Log Started at 2025-10-06 14:29:22 ===
[StringBinder] WhiteLists: Custom exclude packages set: com.mobile.me.ui.NetworkDialog
[StringBinder] StringBinder ignore: com.mobile.me.ui.NetworkDialog (whitelisted/excluded)
[StringBinder] StringBinder execute: com.mobile.me.data.api.ApiService
```

### 3. `stringbinder-mapping-{variant}.txt` — string mapping
Details of the encrypted strings:
```
================================================================================
StringBinder Mapping - Variant: debug
================================================================================
stringbinder impl: io.github.lapdv3012.stringbinder.rc4.StringBinderImpl
stringbinder mode: bytes
api_endpoint -> [encrypted bytes]
user_token -> [encrypted bytes]
```

## Important notes

### ✅ Strings that are encrypted:
- Strings in utility classes, helpers, services
- Strings in data classes, repositories
- Constant strings, strings inside if-else branches
- API keys, secret tokens

### ❌ Strings that are NOT encrypted:
- Empty string `""`
- Kotlin debug expressions: `"getName(...)"`, `"findViewById(...)"`
- Kotlin synthetic variables: `"this$0"`, `"tmp$0"`
- Strings in system packages: `kotlin.*`, `java.*`, `android.*`

### 🔧 If strings are not being encrypted:

**Step 1: Clean build**
```bash
./gradlew clean
./gradlew assembleRelease
```

**Step 2: Enable the debug log**
```groovy
stringbinder {
    enable = true
    debug = true  // Check the log to see which classes are transformed
}
```

Then build and read the log:
```
StringBinder execute: com/your/package/YourClass
StringBinder ignore: com/mobile/demo/BaseFragment
```

**Step 3: Check the config**

If your class is ignored, check:

1. **Is the package correct?**
```groovy
stringbinder {
    binderPackages = ['com.mobile.demo']  // Must contain the class package
}
```

2. **Is the class excluded?**
```groovy
stringbinder {
    excludePackages = []  // Make sure you did not exclude your package by mistake
}
```

3. **Does the class have the `@StringBinderIgnore` annotation?**

**Step 4: Decompile to verify**
```bash
jadx -d output app-release.apk
cat output/sources/com/your/package/YourClass.java
```

Look for strings. If you see:
- `StringBinder.decrypt(...)` → ✅ Encrypted
- `"plaintext"` → ❌ Not encrypted (review the config)

## Example

**Before:**
```java
String apiKey = "sk_live_1234567890";
String text = "Hello World";
```

**After:**
```java
String apiKey = StringBinder.decrypt(new byte[]{-113, 71, ...}, new byte[]{-23, 53, ...});
String text = StringBinder.decrypt(new byte[]{102, -45, ...}, new byte[]{91, -17, ...});
```

## Troubleshooting

**Compile error with Kotlin inline functions:**
- The plugin automatically skips Kotlin Intrinsics expressions
- If it still fails, add the package to `excludePackages`

**Strings are still plaintext after a build:**
- Make sure you build **release**, not debug
- Run `./gradlew clean` before building
- Check whether R8/ProGuard is inlining strings

**Runtime crash:**

Add the ProGuard rules to `app/proguard-rules.pro`:
```proguard
# StringBinder - Keep generated decrypt classes
-keep class **.StringBinder { *; }
-keep class io.github.lapdv3012.stringbinder.** { *; }
```

## ProGuard rules (required for release)

Add to `app/proguard-rules.pro`:

```proguard
# StringBinder
-keep class **.StringBinder { *; }
-keep class io.github.lapdv3012.stringbinder.** { *; }
-keep class * implements io.github.lapdv3012.stringbinder.IStringBinder { *; }

# Prevent string inlining by R8
-dontoptimize
```

**Note:** `-dontoptimize` disables optimization so that R8 does not inline strings. If you do not want to disable it completely, use:

```proguard
-optimizations !code/simplification/string
```

## License

Licensed under the [Apache License 2.0](LICENSE).

```
Copyright 2026 lapdv3012

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0
```
