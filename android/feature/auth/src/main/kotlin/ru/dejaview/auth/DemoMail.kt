package ru.dejaview.auth

internal enum class DemoMail(
    val token: String,
) {
    Confirmation("demo-confirmation"),
    Reset("demo-reset"),
}
