package app.hearth.core.model

enum class UserRole {
    ADMIN,
    FAMILY
}

data class FamilyModeState(
    val currentRole: UserRole = UserRole.ADMIN,
    val pinRequired: Boolean = false,
    val pinCode: String = "1234"
)
