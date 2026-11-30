The game project at its starter state (models and the A.1 Safety Check only, from bc6328c's code), in the
current layout: the rules live in `:core:domain`, package `com.pumpkincoding.starshipdispatch.core.domain`
(the rebuild on the KMP template, 400437c). It's trimmed to that one module with a desktop JVM target, so the
Builder's tests run real Gradle without an Android SDK. The tests copy this folder, so they keep working as the
real game grows.
