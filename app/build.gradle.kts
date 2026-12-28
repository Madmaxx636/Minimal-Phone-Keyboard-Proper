plugins {
	id("com.android.application")
	id("org.jetbrains.kotlin.android")
}

android {
	namespace = "io.github.rickybrent.minimal_symlayer_keyboard"
	compileSdk = 34

	defaultConfig {
		applicationId = "io.github.rickybrent.minimal_symlayer_keyboard"
		minSdk = 29
		targetSdk = 33
		versionCode = 26
		versionName = "0.96-all"
		testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
	}

	// Each release has both: they are the same keyboard apart from how new versions reach it.
	flavorDimensions += "updates"
	productFlavors {
		// Never goes online. New versions are installed by hand.
		create("manual") {
			dimension = "updates"
		}
		// Looks on GitHub for a newer version and installs it.
		create("auto") {
			dimension = "updates"
			buildConfigField("String", "RELEASES_URL", "\"https://github.com/Madmaxx636/Minimal-Phone-Keyboard-Proper/releases\"")
		}
	}

	buildTypes {
		buildFeatures { buildConfig = true }
		debug {
			applicationIdSuffix = ".dev"
			// To try the updater against a local server: -PreleasesUrl=http://10.0.2.2:8000/releases
			providers.gradleProperty("releasesUrl").orNull?.let {
				buildConfigField("String", "RELEASES_URL", "\"$it\"")
			}
		}
		release {
			isMinifyEnabled = false
			proguardFiles(
				getDefaultProguardFile("proguard-android-optimize.txt"),
				"proguard-rules.pro"
			)
			signingConfig = signingConfigs.getByName("debug")
		}
	}
	compileOptions {
		sourceCompatibility = JavaVersion.VERSION_1_8
		targetCompatibility = JavaVersion.VERSION_1_8
	}
	kotlinOptions {
		jvmTarget = "1.8"
	}
}

dependencies {

	implementation("androidx.core:core-ktx:1.9.0")
	implementation("androidx.appcompat:appcompat:1.6.1")
	implementation("com.google.android.material:material:1.11.0")
	implementation("androidx.preference:preference-ktx:1.2.1")
	testImplementation("junit:junit:4.13.2")
	androidTestImplementation("androidx.test.ext:junit:1.1.5")
	androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
}