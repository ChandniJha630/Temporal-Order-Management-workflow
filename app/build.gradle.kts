plugins {
    id("application")
}

repositories {
    mavenCentral()
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

dependencies {
    implementation("io.temporal:temporal-sdk:1.33.0")
    testImplementation("io.temporal:temporal-testing:1.33.0")
}

application {
    mainClass.set("com.amazon.order.starter.OrderStarter")
}

tasks.register<JavaExec>("runWorker") {
    group = "application"
    description = "Run the Temporal worker"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.amazon.order.worker.OrderWorker")
}

tasks.register<JavaExec>("runStarter") {
    group = "application"
    description = "Run the workflow starter"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.amazon.order.starter.OrderStarter")
}
