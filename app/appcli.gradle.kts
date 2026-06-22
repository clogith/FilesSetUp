//@file:OptIn(ExperimentalEncodingApi::class)
//
//import groovy.json.JsonSlurper
//import org.apache.commons.io.output.ByteArrayOutputStream
//import java.net.HttpURLConnection
//import java.net.URL
//import java.nio.file.Files
//import java.security.KeyFactory
//import java.security.Signature
//import java.security.spec.PKCS8EncodedKeySpec
//import java.util.Base64 as JavaBase64
//import kotlin.io.encoding.Base64
//import kotlin.io.encoding.ExperimentalEncodingApi
//
//plugins {
//    alias(libs.plugins.android.application)
//    alias(libs.plugins.jetbrains.kotlin.android)
//    alias(libs.plugins.google.services)
//    alias(libs.plugins.kotlin.serialization)
//    alias(libs.plugins.kotlin.compose)
//}
//
//fun getFlavorsFromConfig(): List<Map<String, Any>> {
//    val candidates = listOf(
//        file("${project.rootDir}/templates/flavor-config.json"),
//        file("${project.rootDir}/flavor-config.json")
//    )
//    val configFile = candidates.firstOrNull { it.exists() }
//    if (configFile == null) {
//        println("getFlavorsFromConfig: no config file found in ${candidates.map { it.absolutePath }}")
//        return emptyList()
//    }
//    println("getFlavorsFromConfig: reading ${configFile.absolutePath}")
//    val text = configFile.readText()
//    println("getFlavorsFromConfig: content preview = ${text.take(120)}")
//    val config = JsonSlurper().parseText(text) as? Map<String, Any>
//    if (config == null) {
//        println("getFlavorsFromConfig: failed to parse as Map")
//        return emptyList()
//    }
//    val flavors = config["flavors"]
//    if (flavors == null) {
//        println("getFlavorsFromConfig: no 'flavors' key, keys found = ${config.keys}")
//        return emptyList()
//    }
//    @Suppress("UNCHECKED_CAST")
//    return flavors as? List<Map<String, Any>> ?: emptyList()
//}
//
//android {
//    namespace = project.findProperty("nameSpaces")?.toString() ?: "com.monasoftware.shares"
//    compileSdk = project.findProperty("compileSDKs")?.toString()?.toInt() ?: 36
//
//    defaultConfig {
//        applicationId = project.findProperty("applicationIds")?.toString() ?: "com.monasoftware.shares"
//        minSdk = project.findProperty("minSDKs")?.toString()?.toInt() ?: 28
//        targetSdk = project.findProperty("targetSDKs")?.toString()?.toInt() ?: 36
//        versionCode = project.findProperty("versionCodes")?.toString()?.toInt() ?: 1
//        versionName = project.findProperty("versionNames")?.toString() ?: "1.0.0"
//
//        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
//        vectorDrawables {
//            useSupportLibrary = true
//        }
//    }
//
//    lint {
//        ignoreWarnings = true
//        checkReleaseBuilds = false
//    }
//
//    signingConfigs {
//        val injectedStoreFile =
//            project.findProperty("android.injected.signing.store.file")?.toString()
//        if (!injectedStoreFile.isNullOrEmpty()) {
//            create("release") {
//                injectedStoreFile.let {
//                    storeFile = file(it)
//                    storePassword = project.findProperty("android.injected.signing.store.password")?.toString()
//                    keyAlias = project.findProperty("android.injected.signing.key.alias")?.toString()
//                    keyPassword = project.findProperty("android.injected.signing.key.password")?.toString()
//                }
//            }
//        }
//    }
//
//    buildTypes {
//        release {
//            isMinifyEnabled = false
//            signingConfig = signingConfigs.findByName("release")
//            proguardFiles(
//                getDefaultProguardFile("proguard-android-optimize.txt"),
//                "proguard-rules.pro"
//            )
//        }
//    }
//    compileOptions {
//        sourceCompatibility = JavaVersion.VERSION_17
//        targetCompatibility = JavaVersion.VERSION_17
//    }
//    kotlinOptions {
//        jvmTarget = "17"
//    }
//    buildFeatures {
//        compose = true
//    }
//
//    packaging {
//        resources {
//            excludes += "/META-INF/{AL2.0,LGPL2.1}"
//        }
//    }
//
//    flavorDimensions += "environment"
//    val flavorsConfig = getFlavorsFromConfig()
//
//    if (flavorsConfig.isEmpty()) {
//        val flavorsFromProp = project.findProperty("appFlavors")
//            ?.toString()
//            ?.split(",")
//            ?.map { it.trim() }
//            ?: listOf("dev", "prod")
//        println("No flavors defined in flavor-config.json, using default flavors: $flavorsFromProp")
//    } else {
//        productFlavors {
//            flavorsConfig.forEach { clientApp ->
//                val appName = clientApp["appName"]?.toString() ?: return@forEach
//                val currentAppName = appName.replace(" ", "")
//                val id = clientApp["applicationId"]?.toString() ?: ""
//
//                create(currentAppName) {
//                    dimension = "environment"
//                    applicationId = id
//                }
//            }
//        }
//    }
//}
//
//afterEvaluate {
//    val bundleTasks = tasks.filter { it.name.startsWith("bundle") && it.name.endsWith("Release") }
//    tasks.register("bundleAllFlavorsRelease") {
//        dependsOn(bundleTasks)
//        doLast {
//            println("All bundle tasks for release flavors have been successfully generated.")
//        }
//    }
//
//    tasks.register("bundleAllFlavorsUnsigned") {
//        val unsigned = bundleTasks.mapNotNull {
//            tasks.findByName(it.name.replace("Release", "ReleaseUnsigned"))
//        }
//        dependsOn(unsigned)
//        doLast {
//            println("All bundle tasks for non-release flavors have been successfully generated.")
//        }
//    }
//}
//
//dependencies {
//    implementation(project(":shareuis"))
//    implementation(project(":robinhoodapi"))
//    implementation(project(":auth"))
//    implementation(platform(libs.firebase.bom))
//    implementation("com.google.firebase:firebase-messaging")
//    implementation("com.google.firebase:firebase-auth")
//    implementation(libs.androidx.work.runtime.ktx)
//    androidTestImplementation("androidx.work:work-testing:2.9.0")
//    implementation("org.jetbrains.androidx.navigation:navigation-compose:2.7.0-alpha07")
//    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
//    implementation("androidx.compose.runtime:runtime-livedata:1.5.3")
//    implementation(libs.okhttp)
//    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
//    implementation("co.yml:ycharts:2.1.0")
//}
//
//tasks.register("getFlavors") {
//    group = "firebase"
//    doLast {
//        val flavors = getFlavorsFromConfig()
//        if (flavors.isEmpty()) {
//            throw GradleException("flavor-config.json is empty or missing — run decodeRemoteFlavors first.")
//        }
//        // Print a sentinel prefix so the shell can grep for it reliably
//        val result = flavors.mapNotNull { it["appName"]?.toString()?.replace(" ", "") }.joinToString("||")
//        println("FLAVORS_RESULT:$result")
//    }
//}
//
//tasks.register("fetchRemoteConfig") {
//    val accountBase64 = project.providers.gradleProperty("baseAccount").orNull
//    val projectId = project.providers.gradleProperty("firebaseProjectId").orNull
//
//    doLast {
//        if (accountBase64.isNullOrEmpty()) {
//            throw GradleException("fetchRemoteConfig: No baseAccount specified.")
//        }
//        if (projectId.isNullOrEmpty()) {
//            throw GradleException("fetchRemoteConfig: No firebaseProjectId specified.")
//        }
//
//        val accountFile = Files.createTempFile("service-account", ".json").toFile()
//        accountFile.writeText(String(Base64.decode(accountBase64.trim())))
//        accountFile.deleteOnExit()
//
//        println("fetchRemoteConfig: accountFile=${accountFile.absolutePath} size=${accountFile.length()}")
//        println("fetchRemoteConfig: projectId=$projectId")
//
//        val outputFile = file("${rootProject.projectDir}/remoteconfig.json")
//        val outputStream = ByteArrayOutputStream()
//        val errorStream = ByteArrayOutputStream()
//
//        val result = exec {
//            environment("GOOGLE_APPLICATION_CREDENTIALS", accountFile.absolutePath)
//            commandLine(
//                "bash", "-c",
//                "firebase remoteconfig:get --project $projectId -o ${outputFile.absolutePath} 2>&1"
//            )
//            standardOutput = outputStream
//            errorOutput = errorStream
//            isIgnoreExitValue = true
//        }
//
//        val stdoutText = outputStream.toString("UTF-8")
//        val stderrText = errorStream.toString("UTF-8")
//
//        println("fetchRemoteConfig: exit=${result.exitValue}")
//        println("fetchRemoteConfig: stdout=\n$stdoutText")
//        println("fetchRemoteConfig: stderr=\n$stderrText")
//
//        if (result.exitValue == 0 && outputFile.exists() && outputFile.length() > 0) {
//            println("fetchRemoteConfig Done: ${outputFile.absolutePath}")
//        } else {
//            throw GradleException(
//                "fetchRemoteConfig Failed (exit=${result.exitValue})\n$stdoutText\n$stderrText"
//            )
//        }
//    }
//}
//
//tasks.register("decodeRemoteFlavors") {
//    group = "firebase"
//    description = "Extracts the Flavors parameter from remoteconfig.json and writes the decoded JSON to flavor-config.json"
//
//    val remoteConfigFile = file("${rootDir.absolutePath}/remoteconfig.json")
//    val flavorConfigFile = file("${rootDir.absolutePath}/templates/flavor-config.json")
////    val baseConfigFile3 = file("${rootDir.absolutePath}/templates/base-config3.json")
////    val baseConfigFile4 = file("${rootDir.absolutePath}/templates/base-config4.json")
////    val baseConfigFile5 = file("${rootDir.absolutePath}/templates/base-config5.json")
//
//
//    doLast {
//        val baseConfigFileOne = file("${rootDir.absolutePath}/templates/base-configOne.json")
//        val baseConfigFileTwo = file("${rootDir.absolutePath}/templates/base-configTwo.json")
//        if (!remoteConfigFile.exists()) {
//            throw GradleException("remoteconfig.json not found — run fetchRemoteConfig first.")
//        }
//
//        val parsed = JsonSlurper().parse(remoteConfigFile) as Map<*, *>
//        val parameters = parsed["parameters"] as? Map<*, *>
//            ?: throw GradleException("No 'parameters' key in remoteconfig.json")
//
//        val flavors = parameters["Flavors"] as? Map<*, *>
//            ?: throw GradleException("No 'Flavors' parameter in remoteconfig.json")
//        val defaultValue = flavors["defaultValue"] as? Map<*, *>
//            ?: throw GradleException("No 'defaultValue' for Flavors parameter")
//        val encoded = defaultValue["value"] as? String
//            ?: throw GradleException("No 'value' in Flavors defaultValue")
//
//        val decodedJson = Base64.decode(encoded).toString(Charsets.UTF_8)
//
//        if(flavorConfigFile.exists()) {
//            flavorConfigFile.delete()
//        }
//        flavorConfigFile.createNewFile()
//
//        flavorConfigFile.writeText(decodedJson)
//        println("Wrote decoded Flavors config to ${flavorConfigFile.absolutePath}")
//        println(decodedJson)
//
//        val bases = parameters["bases"] as? Map<*, *>
//            ?: throw GradleException("No 'Flavors' parameter in remoteconfig.json")
//        val baseValue = bases["defaultValue"] as? Map<*, *>
//            ?: throw GradleException("No 'defaultValue' for Flavors parameter")
//        val base64 = baseValue["value"] as? String
//            ?: throw GradleException("No 'value' in Flavors defaultValue")
//        //TODO create multiple json keys for different projects.
//        // basesRaw is a JSON string like { "base1": "ewog...", "base2": "ewog..." }
//        val basesMap = JsonSlurper().parseText(base64) as? Map<*, *>
//            ?: throw GradleException("Could not parse bases value as JSON map")
//        val baseOne64 = basesMap["base1"] as? String
//            ?: throw GradleException("No 'base1' in bases map")
//        val baseTwo64 = basesMap["base2"] as? String
//            ?: throw GradleException("No 'base2' in bases map")
//
//        val decodedBaseOne = Base64.decode(baseOne64.trim()).toString(Charsets.UTF_8)
//        val decodedBaseTwo = Base64.decode(baseTwo64.trim()).toString(Charsets.UTF_8)
//
//
//        if(baseConfigFileOne.exists()) {
//            baseConfigFileOne.delete()
//        }
//        baseConfigFileOne.createNewFile()
//
//        baseConfigFileOne.writeText(decodedBaseOne)
//
//        if(baseConfigFileTwo.exists()) {
//            baseConfigFileTwo.delete()
//        }
//        baseConfigFileTwo.createNewFile()
//
//        baseConfigFileTwo.writeText(decodedBaseTwo)
//        println("Wrote decoded Flavors config to ${baseConfigFileOne.absolutePath}")
//        println(decodedBaseOne)
//    }
//}
//
//tasks.register("createFolders") {
//    val clientEntryProvider = project.providers.gradleProperty("client").orNull
//    doLast {
//        val clientEntry = clientEntryProvider?.replace("||", "")?.replace("[", "")?.replace("]", "")
//        if (clientEntry.isNullOrEmpty()) {
//            println("No client specified.")
//            return@doLast
//        }
//
//        val flavors = getFlavorsFromConfig()
//        val client = flavors.find { it["appName"]?.toString()?.replace(" ", "") == clientEntry }
//        if (client == null || client.toString().equals("shares", true)) {
//            println("Client $clientEntry not found in flavor-config.json.")
//            return@doLast
//        }
//
//        val clientApp = clientEntry.replace(" ", "")
//        println("Creating folders for client: ${project.rootDir.absolutePath}")
//
//        listOf("", "/res").forEach { subDir ->
//            val folder = file("${project.rootDir}/app/src/$clientApp$subDir")
//            if (!folder.exists()) {
//                folder.mkdirs()
//                println("Created folder: ${folder.absolutePath}")
//            } else {
//                println("Folder already exists: ${folder.absolutePath}")
//            }
//        }
//    }
//}
//
//tasks.register("deleteResourceFile") {
//    description = "Deletes the resource files in the given client flavor."
//    val clientEntryProvider = project.providers.gradleProperty("client").orNull
//    doLast {
//        val clientEntry = clientEntryProvider?.replace("||", "")?.replace("[", "")?.replace("]", "")
//        if (clientEntry.isNullOrEmpty()) {
//            println("No client specified.")
//            return@doLast
//        }
//
//        val flavors = getFlavorsFromConfig()
//        val client = flavors.find { it["appName"]?.toString()?.replace(" ", "") == clientEntry }
//        if (client == null || client.toString().equals("shares", true)) {
//            println("Client $clientEntry not found in flavor-config.json.")
//            return@doLast
//        }
//
//        val flavorName = clientEntry.replace(" ", "")
//        val resDir = file("${project.rootDir}/app/src/$flavorName/res")
//        if (resDir.exists() && resDir.path != "${project.rootDir}/app/src/main/res") {
//            resDir.listFiles()?.forEach { if (it.isDirectory) it.deleteRecursively() }
//            println("Completed deleting resource files in $flavorName")
//        } else {
//            println("Res directory does not exist: $resDir")
//        }
//    }
//}
//
//tasks.register("createDevelopFolder") {
//    description = "Creates the develop folder if it doesn't exist."
//    doLast {
//        var racine = rootDir.absolutePath
//        var developDir = file("$racine/app/src/Shares")
//        if(!developDir.exists()){
//            developDir.mkdirs()
//        }
//    }
//}
//
//tasks.register("fetchManifestFile") {
//    description = "Fetches the AndroidManifest.xml file for the given client flavor."
//    val clientEntryProvider = project.providers.gradleProperty("client").orNull
//    doLast {
//        val clientEntry = clientEntryProvider
//            ?.replace("||", "")
//            ?.replace("[", "")
//            ?.replace("]", "")
//            ?.trim()
//
//        if (clientEntry.isNullOrEmpty()) {
//            println("No client specified.")
//            return@doLast
//        }
//
//        val flavors = getFlavorsFromConfig()
//        val client = flavors.find {
//            it["appName"]?.toString()?.replace(" ", "")?.trim() == clientEntry
//        }
//        if (client == null || client.toString().equals("shares", true)) {
//            println("fetchManifestFile: client not found for '$clientEntry'")
//            return@doLast
//        }
//
//        val flavorName = client["appName"]?.toString()?.trim()
//            ?.replace(" ", "")
//            ?.replace("||", "")
//            ?.trim()
//            ?: return@doLast
//
//        val flavorId = client["applicationId"]?.toString()
//            ?.replace(" ", "")
//            ?.replace("[", "")
//            ?.replace("]", "")
//            ?.trim()
//            ?: run {
//                println("fetchManifestFile: no applicationId for '$flavorName'")
//                return@doLast
//            }
//
//        val sourceFile = file("${project.rootDir}/templates/manifest.xml")
//        if (!sourceFile.exists()) {
//            println("fetchManifestFile: templates/manifest.xml not found")
//            return@doLast
//        }
//
//        // $custom = fully qualified Application class, e.g. com.monasoftware.shares.SharesApp
//        val applicationClass = client["applicationClass"]?.toString()?.trim()
//            ?: "${flavorId}.SharesApp"
//
//        val manifestText = sourceFile.readText()
//            .replace("\$custom", applicationClass)
//
//        val targetFile = file("${project.rootDir}/app/src/$flavorName/AndroidManifest.xml")
//        targetFile.parentFile?.mkdirs()
//        targetFile.writeText(manifestText)
//
//        println("fetchManifestFile Done: $flavorName → android:name=$applicationClass")
//    }
//}
//
//tasks.register("checkConfigFile") {
//    description = "Checks the config file for errors."
//    doLast {
//        val racine = rootDir.absolutePath
//        val configFile = file("$racine/templates/flavor-config.json")
//        println(configFile.absolutePath)
//        println(configFile.readText())
//    }
//}
//
//tasks.register("fetchGoogleServices") {
//    description = "Fetches the Google Services JSON file for the given client flavor."
//    val clientEntryProvider =
//        project.providers.gradleProperty("client").orNull
//
//    doLast {
//
//        if (clientEntryProvider.isNullOrEmpty()) {
//            println("fetchGoogleServices: no client specified")
//            return@doLast
//        }
//
//        val racine = rootDir.absolutePath
//
//        val configFile =
//            file("$racine/templates/flavor-config.json")
//
//        if (!configFile.exists()) {
//            println("fetchGoogleServices: flavor-config.json not found")
//            return@doLast
//        }
//
//        val clientEntry =
//            clientEntryProvider
//                .replace("||", "")
//                .replace("[", "")
//                .replace("]", "")
//                .trim()
//
//        val config =
//            JsonSlurper().parseText(configFile.readText()) as? Map<String, Any>
//
//        @Suppress("UNCHECKED_CAST")
//        val flavors =
//            config?.get("flavors") as? List<Map<String, Any>>
//                ?: emptyList()
//
//        val client = flavors.find {
//            it["appName"]
//                ?.toString()
//                ?.replace(" ", "")
//                ?.trim() == clientEntry
//        }
//
//        if (client == null) {
//            println("fetchGoogleServices: client not found for '$clientEntry'")
//            return@doLast
//        }
//
//        val flavorName =
//            client["appName"]
//                ?.toString()
//                ?.trim()
//                ?.replace(" ", "")
//                ?.replace("||", "")
//                ?.trim()
//                ?: run {
//                    println("fetchGoogleServices: invalid flavorName")
//                    return@doLast
//                }
//
//        val applicationId =
//            client["applicationId"]
//                ?.toString()
//                ?.trim()
//                ?: run {
//                    println("fetchGoogleServices: no applicationId")
//                    return@doLast
//                }
//
//        val projectId =
//            client["firebaseProject"]
//                ?.toString()
//                ?.trim()
//                ?: run {
//                    println("fetchGoogleServices: no firebaseProject")
//                    return@doLast
//                }
//
//        val appLongId =
//            client["appId"]
//                ?.toString()
//                ?.trim()
//                ?: run {
//                    println("fetchGoogleServices: no appId")
//                    return@doLast
//                }
//
//        val baseName =
//            client["playAccount"]
//                ?.toString()
//                ?.trim()
//                ?.replace(" ", "")
//                ?.replace("||", "")
//                ?.trim()
//
//        val fileName = when (baseName) {
//            "base1" -> "base-configOne.json"
//            "base2" -> "base-configTwo.json"
//            else -> "base-configOne.json"
//        }
//
//        println(
//            "fetchGoogleServices: flavorName=$flavorName " +
//                    "baseName=$baseName fileName=$fileName"
//        )
//
//        println(
//            "fetchGoogleServices: projectId=$projectId " +
//                    "appLongId=$appLongId"
//        )
//
//        val baseConfigFile =
//            file("$racine/templates/$fileName")
//
//        if (!baseConfigFile.exists()) {
//            println(
//                "fetchGoogleServices: $fileName not found at " +
//                        baseConfigFile.absolutePath
//            )
//            return@doLast
//        }
//
//        val accountFile =
//            Files.createTempFile("service-account", ".json").toFile()
//
//        accountFile.writeText(baseConfigFile.readText())
//        accountFile.deleteOnExit()
//
//        println(
//            "fetchGoogleServices: accountFile=${accountFile.absolutePath} " +
//                    "size=${accountFile.length()}"
//        )
//
//        val outputStream = ByteArrayOutputStream()
//        val errorStream = ByteArrayOutputStream()
//
//        val result = exec {
//
//            environment(
//                "GOOGLE_APPLICATION_CREDENTIALS",
//                accountFile.absolutePath
//            )
//
//            commandLine(
//                "bash",
//                "-c",
//                """
//            firebase apps:sdkconfig ANDROID $appLongId \
//            --project $projectId \
//            --json
//            """.trimIndent()
//            )
//
//            standardOutput = outputStream
//            errorOutput = errorStream
//
//            isIgnoreExitValue = true
//        }
//
//        println("Firebase exit code: ${result.exitValue}")
//
//        println(
//            "Firebase stderr:\n${errorStream.toString("UTF-8")}"
//        )
//
//        if (result.exitValue != 0) {
//            println("fetchGoogleServices failed for $flavorName")
//            return@doLast
//        }
//
//        val rawOutput = outputStream.toString("UTF-8")
//
//        val parsed =
//            JsonSlurper().parseText(rawOutput) as? Map<String, Any>
//                ?: run {
//                    println("fetchGoogleServices: failed to parse firebase output")
//                    return@doLast
//                }
//
//        val googleServices: Map<String, Any> =
//
//            // Direct google-services.json structure
//            if (parsed.containsKey("client")) {
//
//                parsed
//
//            } else {
//
//                // Wrapped Firebase CLI response
//                val resultMap =
//                    parsed["result"] as? Map<String, Any>
//                        ?: run {
//                            println("fetchGoogleServices: missing result object")
//                            return@doLast
//                        }
//
//                val fileContents =
//                    resultMap["fileContents"]
//                        ?.toString()
//                        ?: run {
//                            println("fetchGoogleServices: missing fileContents")
//                            return@doLast
//                        }
//
//                JsonSlurper().parseText(fileContents) as Map<String, Any>
//            }
//
//        @Suppress("UNCHECKED_CAST")
//        val allClients =
//            googleServices["client"] as? List<Map<String, Any>>
//                ?: emptyList()
//
//        println(
//            "fetchGoogleServices: expected applicationId=$applicationId"
//        )
//
//        val matchingClient = allClients.filter { entry ->
//
//            val clientInfo =
//                entry["client_info"] as? Map<String, Any>
//
//            val androidClientInfo =
//                clientInfo?.get("android_client_info")
//                        as? Map<String, Any>
//
//            val packageName =
//                androidClientInfo
//                    ?.get("package_name")
//                    ?.toString()
//
//            println(
//                "fetchGoogleServices: found packageName=$packageName"
//            )
//
//            packageName == applicationId
//        }
//
//        if (matchingClient.isEmpty()) {
//
//            println(
//                "fetchGoogleServices: no client matched " +
//                        "applicationId=$applicationId"
//            )
//
//            println("Available clients:")
//
//            allClients.forEach { entry ->
//
//                val clientInfo =
//                    entry["client_info"] as? Map<String, Any>
//
//                val androidClientInfo =
//                    clientInfo?.get("android_client_info")
//                            as? Map<String, Any>
//
//                val packageName =
//                    androidClientInfo
//                        ?.get("package_name")
//                        ?.toString()
//
//                println(" - $packageName")
//            }
//
//            return@doLast
//        }
//
//        val filtered = googleServices.toMutableMap()
//
//        filtered["client"] = matchingClient
//
//        val json =
//            groovy.json.JsonOutput.toJson(filtered)
//
//        val targetDir =
//            file("$racine/app/src/$flavorName")
//
//        if (!targetDir.exists()) {
//            targetDir.mkdirs()
//        }
//
//        val outputFile =
//            file("$targetDir/google-services.json")
//
//        outputFile.writeText(
//            groovy.json.JsonOutput.prettyPrint(json)
//        )
//
//        println(
//            "fetchGoogleServices done: wrote config for " +
//                    "$applicationId → ${outputFile.absolutePath}"
//        )
//    }
//}
//
//tasks.register("generateClientGradle") {
//
//    description = "Generates a build.gradle.kts file for the given client flavor."
//    doLast {
//        val clientEntryProvider = project.providers.gradleProperty("client").orNull
//        if(clientEntryProvider.isNullOrEmpty()) {
//            println("No client specified.")
//            return@doLast
//        }
//        val racine = rootDir.absolutePath
//        val configFile = file("$racine/templates/flavor-config.json")
//
//        if(!configFile.exists()) {
//            println("generateClientGradle: flavor-config.json not found")
//            return@doLast
//        }
//
//        val clientEntry = clientEntryProvider.replace("||", "")
//            .replace("[","")
//            .replace("]", "")
//            .trim()
//
//        val config = JsonSlurper().parseText(configFile.readText()) as? Map<String, Any>
//        @Suppress("UNCHECKED_CAST")
//        val flavors = config?.get("flavors") as? List<Map<String, Any>> ?: emptyList()
//        val client = flavors.find { it["appName"]?.toString()?.trim() == clientEntry }
//
//        if(client == null) {
//            println("generateClientGradle: client not found")
//            return@doLast
//        }
//
//        val sourceFile = file("${project.rootDir}/templates/build.gradle.kts")
//        if(!sourceFile.exists()) {
//            println("generateClientGradle: build.gradle.kts not found")
//            return@doLast
//        }
//
//        val targetDir = file("$racine/app/src/$clientEntry")
//        if(!targetDir.exists()) {
//            targetDir.mkdirs()
//        }
//        val flavorName = client["appName"]?.toString()
//            ?.replace(" ", "")
//            ?.replace("[", "")
//            ?.replace("]", "")
//            ?.trim()
//
//        if(!flavorName.equals("shares", true)) {
//            file("$targetDir/build.gradle.kts").writeText(sourceFile.readText())
//        }
//        println("generateClientGradle Done")
//    }
//}
//
//tasks.register("updateGradleVersion") {
//    description = "Updates the gradle.properties file for the given client flavor."
//    doLast {
//        val clientEntryProvider = project.providers.gradleProperty("client").orNull
//        if(clientEntryProvider.isNullOrEmpty()) {
//            println("No client specified.")
//            return@doLast
//        }
//
//        val racine = rootDir.absolutePath
//        val clientEntry = clientEntryProvider.replace("||", "")
//            .replace("[","")
//            .replace("]", "")
//            .trim()
//
//        val gradleFile = file("$racine/app/src/$clientEntry/build.gradle.kts")
//        if(!gradleFile.exists()) {
//            println("updateGradleVersion: build.gradle.kts not found")
//            return@doLast
//        }
//        val flavors = getFlavorsFromConfig()
//        val client = flavors.find { it["appName"]?.toString()?.trim() == clientEntry }
//        if(client == null) {
//            println("updateGradleVersion: client not found")
//            return@doLast
//        }
//
//        val rootGradleProps = file("$racine/gradle.properties")
//        if(!rootGradleProps.exists()) {
//            println("updateGradleVersion: gradle.properties not found")
//            return@doLast
//        }
//        val flavorId = client["applicationId"]?.toString()
//        val flavorName = client["appName"]?.toString()
//            ?.replace(" ", "")
//            ?.replace("[", "")
//            ?.replace("]", "")
//            ?.trim()?:""
//
//        val destDir = file("$racine/app/src/$flavorName")
//        if(!destDir.exists()) {
//            destDir.mkdirs()
//            println("updateGradleVersion: created $destDir")
//        }
//
//        if(!flavorName.equals("shares", true)) {
//            val text = rootGradleProps.readText()
//                .replace("com.monasoftware.shares", flavorId.toString())
//            val propFile = file("$destDir/gradle.properties")
//            propFile.writeText(text)
//            println("updateGradleVersion: updated gradle.properties for: $flavorName")
//        }
//    }
//}
//
//tasks.register("fetchStringsFile") {
//    description = "Fetches the strings.xml file for the given client flavor."
//    val clientEntryProvider = project.providers.gradleProperty("client").orNull
//
//    doLast {
//        val clientEntry = clientEntryProvider?.replace("||", "")?.replace("[", "")?.replace("]", "")
//        if (clientEntry.isNullOrEmpty()) {
//            println("No client specified.")
//            return@doLast
//        }
//
//        val flavors = getFlavorsFromConfig()
//        val client = flavors.find { it["appName"]?.toString()
//            ?.replace(" ","")?.trim() == clientEntry }
//        if (client == null) {
//            println("fetchStringsFile: client not found")
//            return@doLast
//        }
//
//        val appName = client["appName"]?.toString()?.trim() ?: ""
//        val flavorName = appName.replace(" ", "").replace("||", "").replace("[", "").replace("]", "")
//
//        val sourceFile = file("${project.rootDir}/templates/strings.xml")
//        if (!sourceFile.exists()) {
//            println("fetchStringsFile: strings.xml template not found")
//            return@doLast
//        }
//
//        println("fetchStringsFile for : $appName")
//        val stringsText = sourceFile.readText().replace("\$NameBelowIcon", appName)
//
//        if(!flavorName.equals("shares", true)) {
//            val targetDir = file("${project.rootDir}/app/src/$flavorName/res/values")
//            if (!targetDir.exists()) {
//                targetDir.mkdirs()
//            }
//
//            file("$targetDir/strings.xml").writeText(stringsText)
//            println("fetchStringsFile Done: ${targetDir.absolutePath}/strings.xml")
//            println(file("$targetDir/strings.xml").readText())
//        }
//    }
//}
//
//tasks.register("moveSharesGoogleFile") {
//    doLast {
//        val root = rootDir.absolutePath
//
//        val source = file("$root/app/src/Shares/google-services.json")
//        val target = file("$root/app/google-services.json")
//
//        if (!source.exists()) {
//            throw GradleException(
//                "Missing generated Shares google-services.json at: ${source.path}. " +
//                        "Run fetchGoogleServices first."
//            )
//        }
//
//        target.parentFile.mkdirs()
//        target.writeBytes(source.readBytes())
//
//        println("moveSharesGoogleFile Done")
//    }
//}
//
//tasks.register("moveGoogleServicesFile") {
//    description = "Moves the google-services.json file to the root directory."
//    val clientEntryProvider = project.providers.gradleProperty("client").orNull
//    doLast {
//        val clientEntry = clientEntryProvider?.replace("||", "")?.replace("[", "")?.replace("]", "")
//        if (clientEntry.isNullOrEmpty()) {
//            println("No client specified.")
//            return@doLast
//        }
//        val flavors = getFlavorsFromConfig()
//        val client = flavors.find { it["appName"]?.toString()
//            ?.replace(" ","")?.trim() == clientEntry }
//
//        val appName = client?.get("appName")?.toString()?.trim() ?: ""
//        val flavorName = appName.replace(" ", "").replace("||", "").replace("[", "").replace("]", "")
//        val racine = rootDir.absolutePath
//        val targetDir = file("$racine/app/src/$flavorName/google-services.json")
//        if (!targetDir.exists()) {
//            return@doLast
//        }
//        val previousFile = file("$racine/app/google-services.json")
//        if(previousFile.exists()) {
//            previousFile.delete()
//        }
//
//        file("$racine/app/src/$flavorName/google-services.json")
//            .copyTo(file("$racine/app/google-services.json"))
//
//        println("moveGoogleServicesFile Done")
//    }
//}
//
//tasks.register("generateClientApk") {
//    description = "Generates an APK for the given client flavor."
//    doLast {
//        val clientEntryProvider = project.providers.gradleProperty("client").orNull
//        if (clientEntryProvider.isNullOrEmpty()) {
//            println("No client specified.")
//            return@doLast
//        }
//
//        val clientEntry = clientEntryProvider
//            .replace("||", "")
//            .replace("[", "")
//            .replace("]", "")
//            .trim()
//
//        // Capitalize first letter to match Gradle task naming convention
//        // e.g. "shares" -> "assembleSharesRelease"
//        println("generateClientApk: $clientEntry")
//        val flavorCapitalized = clientEntry.replaceFirstChar { it.uppercase() }
//        val taskName = "assemble${flavorCapitalized}Release"
//
//        println("Triggering build task: $taskName")
//
//        val buildTask = project.tasks.findByName(taskName)
//            ?: throw GradleException("Task '$taskName' not found — is '$clientEntry' a valid Android flavor?")
//
//        buildTask.actions.forEach { it.execute(buildTask) }
//    }
//}
//
//tasks.register("uploadToPlayStore") {
//    group = "publishing"
//    description = "Uploads the AAB for the given client flavor to Play Store internal track."
//
//    val clientEntryProvider = project.providers.gradleProperty("client").orNull
//    val aabDirProvider = project.providers.gradleProperty("aabDir").orNull
//
//    doLast {
//        val clientEntry = clientEntryProvider
//            ?.replace("||", "")?.replace("[", "")?.replace("]", "")?.trim()
//
//        if (clientEntry.isNullOrEmpty()) {
//            println("uploadToPlayStore: no client specified")
//            return@doLast
//        }
//
//        val flavors = getFlavorsFromConfig()
//        val client = flavors.find {
//            it["appName"]?.toString()?.replace(" ", "")?.trim() == clientEntry
//        } ?: run {
//            println("uploadToPlayStore: client '$clientEntry' not found")
//            return@doLast
//        }
//
//        val applicationId = client["applicationId"]?.toString()?.trim()
//            ?: run {
//                println("uploadToPlayStore: no applicationId")
//                return@doLast
//            }
//
//        val baseName = client["playAccount"]?.toString()?.trim()
//            ?.replace(" ", "")?.replace("||", "")?.trim()
//
//        val fileName = when (baseName) {
//            "base1" -> "base-configOne.json"
//            "base2" -> "base-configTwo.json"
//            else    -> "base-configOne.json"
//        }
//
//        val serviceAccountFile = file("${rootDir.absolutePath}/templates/$fileName")
//        if (!serviceAccountFile.exists()) {
//            println("uploadToPlayStore: $fileName not found")
//            return@doLast
//        }
//
//        val flavorName = client["appName"]?.toString()?.replace(" ", "")?.trim() ?: clientEntry
//        val aabDir = aabDirProvider ?: "${project.buildDir}/outputs/bundle/${flavorName}Release"
//        val aabFile = fileTree(aabDir) { include("**/*.aab") }.files.firstOrNull()
//            ?: run {
//                println("uploadToPlayStore: no AAB found in $aabDir")
//                return@doLast
//            }
//
//        println("uploadToPlayStore: uploading ${aabFile.name} for $applicationId")
//        println("uploadToPlayStore: using service account $fileName")
//
//        // ── Parse service account JSON ────────────────────────────────────────
//        val sa = JsonSlurper().parse(serviceAccountFile) as Map<*, *>
//        val clientEmail  = sa["client_email"].toString()
//        val privateKeyPem = sa["private_key"].toString()
//        val tokenUri     = sa["token_uri"]?.toString()
//            ?: "https://oauth2.googleapis.com/token"
//
//        // ── Build JWT and exchange for access token ───────────────────────────
//        fun base64Url(bytes: ByteArray): String =
//            JavaBase64.getUrlEncoder().withoutPadding().encodeToString(bytes)
//
//        val now = System.currentTimeMillis() / 1000
//        val header  = base64Url("""{"alg":"RS256","typ":"JWT"}""".toByteArray())
//        val payload = base64Url("""
//            {
//              "iss":"$clientEmail",
//              "scope":"https://www.googleapis.com/auth/androidpublisher",
//              "aud":"$tokenUri",
//              "iat":$now,
//              "exp":${now + 3600}
//            }
//        """.trimIndent().toByteArray())
//
//        val signingInput = "$header.$payload"
//
//        // Strip PEM headers and decode key
//        val pemBody = privateKeyPem
//            .replace("-----BEGIN PRIVATE KEY-----", "")
//            .replace("-----END PRIVATE KEY-----", "")
//            .replace("\\n", "")
//            .replace("\n", "")
//            .trim()
//        val keyBytes = Base64.decode(pemBody)
//        val privateKey = KeyFactory.getInstance("RSA")
//            .generatePrivate(PKCS8EncodedKeySpec(keyBytes))
//
//        val signature = Signature.getInstance("SHA256withRSA").run {
//            initSign(privateKey)
//            update(signingInput.toByteArray())
//            base64Url(sign())
//        }
//
//        val jwt = "$signingInput.$signature"
//
//        // Exchange JWT for access token
//        fun httpPost(urlStr: String, body: String, contentType: String, token: String? = null): String {
//            val url = URL(urlStr)
//            val conn = url.openConnection() as HttpURLConnection
//            conn.requestMethod = "POST"
//            conn.doOutput = true
//            conn.setRequestProperty("Content-Type", contentType)
//            token?.let { conn.setRequestProperty("Authorization", "Bearer $it") }
//            conn.outputStream.use { it.write(body.toByteArray()) }
//            val code = conn.responseCode
//            val response = try {
//                conn.inputStream.bufferedReader().readText()
//            } catch (e: Exception) {
//                conn.errorStream?.bufferedReader()?.readText() ?: ""
//            }
//            println("POST $urlStr → $code")
//            if (code !in 200..299) throw GradleException("HTTP $code: $response")
//            return response
//        }
//
//        fun httpPut(urlStr: String, body: String, token: String): String {
//            val url = URL(urlStr)
//            val conn = url.openConnection() as HttpURLConnection
//            conn.requestMethod = "PUT"
//            conn.doOutput = true
//            conn.setRequestProperty("Content-Type", "application/json")
//            conn.setRequestProperty("Authorization", "Bearer $token")
//            conn.outputStream.use { it.write(body.toByteArray()) }
//            val code = conn.responseCode
//            val response = try {
//                conn.inputStream.bufferedReader().readText()
//            } catch (e: Exception) {
//                conn.errorStream?.bufferedReader()?.readText() ?: ""
//            }
//            println("PUT $urlStr → $code")
//            if (code !in 200..299) throw GradleException("HTTP $code: $response")
//            return response
//        }
//
//        fun httpPostBinary(urlStr: String, file: File, token: String): String {
//            val url = URL(urlStr)
//            val conn = url.openConnection() as HttpURLConnection
//            conn.requestMethod = "POST"
//            conn.doOutput = true
//            conn.setRequestProperty("Content-Type", "application/octet-stream")
//            conn.setRequestProperty("Authorization", "Bearer $token")
//            conn.setRequestProperty("Content-Length", file.length().toString())
//            conn.outputStream.use { out -> file.inputStream().use { it.copyTo(out) } }
//            val code = conn.responseCode
//            val response = try {
//                conn.inputStream.bufferedReader().readText()
//            } catch (e: Exception) {
//                conn.errorStream?.bufferedReader()?.readText() ?: ""
//            }
//            println("POST binary $urlStr → $code")
//            if (code !in 200..299) throw GradleException("HTTP $code: $response")
//            return response
//        }
//
//        // Get access token
//        val tokenBody = "grant_type=urn%3Aietf%3Aparams%3Aoauth%3Agrant-type%3Ajwt-bearer&assertion=$jwt"
//        val tokenResponse = httpPost(tokenUri, tokenBody, "application/x-www-form-urlencoded")
//        val accessToken = (JsonSlurper().parseText(tokenResponse) as Map<*, *>)["access_token"].toString()
//        println("uploadToPlayStore: access token obtained")
//
//        val baseUrl = "https://androidpublisher.googleapis.com/androidpublisher/v3/applications/$applicationId"
//        val uploadBaseUrl = "https://androidpublisher.googleapis.com/upload/androidpublisher/v3/applications/$applicationId"
//
//        // 1. Open edit
//        val editResponse = httpPost("$baseUrl/edits", "{}", "application/json", accessToken)
//        val editId = (JsonSlurper().parseText(editResponse) as Map<*, *>)["id"].toString()
//        println("uploadToPlayStore: edit opened id=$editId")
//
//        // 2. Upload AAB
//        val uploadResponse = httpPostBinary(
//            "$uploadBaseUrl/edits/$editId/bundles?uploadType=media",
//            aabFile,
//            accessToken
//        )
//        val versionCode = (JsonSlurper().parseText(uploadResponse) as Map<*, *>)["versionCode"].toString()
//        println("uploadToPlayStore: uploaded versionCode=$versionCode")
//
//        // 3. Assign to internal track
//        val trackBody = """{"track":"internal","releases":[{"status":"completed","versionCodes":["$versionCode"]}]}"""
//        val trackResponse = httpPut("$baseUrl/edits/$editId/tracks/internal", trackBody, accessToken)
//        println("uploadToPlayStore: track assigned = $trackResponse")
//
//        // 4. Commit edit
//        val commitResponse = httpPost("$baseUrl/edits/$editId:commit", "", "application/json", accessToken)
//        println("uploadToPlayStore: committed = $commitResponse")
//
//        println("uploadToPlayStore: Done for $applicationId")
//    }
//}
//
//tasks.register("deleteFlavors") {
//    description = "Deletes the flavor-config.json file."
//    doLast {
//        val flavorConfigFile = file("${rootDir.absolutePath}/templates/flavor-config.json")
//        if (flavorConfigFile.exists()) {
//            flavorConfigFile.delete()
//            println("Deleted ${flavorConfigFile.absolutePath}")
//        }
//    }
//}