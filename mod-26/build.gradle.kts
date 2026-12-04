// Pulsar Client para o Minecraft 26.2 (Fabric Loader, sem Loom).
// A 26.2 vem sem ofuscação (nomes da Mojang no próprio jar), então não há mapeamento: o código compila direto
// contra o jar do jogo e as bibliotecas dele, que o preparar.sh baixa para a pasta deps (versão em deps/versao.txt).
plugins {
    java
}

group = "dev.pulsarclient"
version = Regex("VERSION = \"([^\"]+)\"").find(file("src/main/java/dev/pulsarclient/PulsarClient.java").readText())!!.groupValues[1]

base {
    archivesName.set("pulsar-26.2")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

dependencies {
    compileOnly(fileTree("deps") { include("*.jar") })
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(25)
}

tasks.processResources {
    inputs.property("version", project.version)
    filesMatching("fabric.mod.json") {
        expand("version" to project.version)
    }
}

