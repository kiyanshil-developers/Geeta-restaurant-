package com.example.auth

import com.example.data.RestaurantBranch
import com.example.data.UserRole
import java.security.MessageDigest

sealed interface PortalAuthResult {
    data class Unlocked(
        val role: UserRole,
        val displayName: String,
        val branch: RestaurantBranch? = null,
        val customerEmail: String? = null
    ) : PortalAuthResult

    data class Failed(val errorMessage: String) : PortalAuthResult
}

object RolePortalAuth {
    private const val SALT = "geeta_restaurant_portal_v1:"
    private const val STAFF_PASS_SHA256 =
        "0351f9f56cb8638a2674eb38e54b2e26f36a11fb62e9cfad52341f639a8389d1" // GEETA2027

    private const val KITCHEN_VESU = "Kitchen.vesu"
    private const val HOST_VESU = "Host.vesu"
    private const val KITCHEN_BHATAR = "Kitchen.bhatar"
    private const val HOST_BHATAR = "Host.bhatar"
    private const val OWNER_USER = "owner"

    private val STAFF_USERNAMES_LOWER = setOf(
        KITCHEN_VESU.lowercase(),
        HOST_VESU.lowercase(),
        KITCHEN_BHATAR.lowercase(),
        HOST_BHATAR.lowercase(),
        OWNER_USER.lowercase()
    )

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$")
    private val PHONE_ALLOWED_REGEX = Regex("^[0-9\\s\\-]+$")

    fun isStaffUsername(rawIdentifier: String): Boolean {
        val normalized = rawIdentifier.trim().lowercase()
        return normalized in STAFF_USERNAMES_LOWER
    }

    fun isOwnerUsername(rawIdentifier: String): Boolean =
        rawIdentifier.trim().equals(OWNER_USER, ignoreCase = true)

    fun staffRoleLabel(rawIdentifier: String): String? = when (rawIdentifier.trim().lowercase()) {
        KITCHEN_VESU.lowercase() -> "Vesu Kitchen Login"
        HOST_VESU.lowercase() -> "Vesu Host Login"
        KITCHEN_BHATAR.lowercase() -> "Bhatar Kitchen Login"
        HOST_BHATAR.lowercase() -> "Bhatar Host Login"
        OWNER_USER.lowercase() -> "Supreme Owner Login"
        else -> null
    }

    fun sanitizePhone(rawPhone: String?): String? {
        val digits = rawPhone?.filter { it.isDigit() }.orEmpty()
        return digits.takeIf { it.length == 10 }
    }

    fun validateOptionalPhone(rawPhone: String?): String? {
        val trimmed = rawPhone?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        if (!PHONE_ALLOWED_REGEX.matches(trimmed)) {
            return "Phone number can only include digits."
        }
        val digitCount = trimmed.count { it.isDigit() }
        if (digitCount != 10) {
            return "Please enter an exact 10-digit mobile number or leave it blank."
        }
        return null
    }

    fun validateRequiredPhone(rawPhone: String?): String? {
        val trimmed = rawPhone?.trim().orEmpty()
        if (trimmed.isEmpty()) {
            return "10-digit mobile / WhatsApp number is compulsory to receive your bill invoice."
        }
        if (!PHONE_ALLOWED_REGEX.matches(trimmed)) {
            return "Mobile number must contain digits only (no country code or symbols)."
        }
        val digitCount = trimmed.count { it.isDigit() }
        if (digitCount != 10) {
            return "Please enter an exact 10-digit mobile number only."
        }
        return null
    }

    fun authenticate(rawIdentifier: String, rawPassword: String): PortalAuthResult {
        val identifier = rawIdentifier.trim()
        val normalized = identifier.lowercase()
        val password = rawPassword.trim()

        if (identifier.isEmpty()) {
            return PortalAuthResult.Failed(
                "Enter your email, or staff username (Kitchen.vesu, Host.vesu, Kitchen.bhatar, Host.bhatar, owner)."
            )
        }

        // Branch-locked Staff Portals & Supreme Owner Portal (exact password GEETA2027)
        if (normalized in STAFF_USERNAMES_LOWER) {
            val passwordOk = constantTimeEquals(sha256(SALT + password), STAFF_PASS_SHA256)
            return when (normalized) {
                KITCHEN_VESU.lowercase() -> if (passwordOk) {
                    PortalAuthResult.Unlocked(
                        role = UserRole.KITCHEN,
                        displayName = "Vesu Kitchen",
                        branch = RestaurantBranch.VESU
                    )
                } else {
                    PortalAuthResult.Failed("Incorrect password for Kitchen.vesu.")
                }
                HOST_VESU.lowercase() -> if (passwordOk) {
                    PortalAuthResult.Unlocked(
                        role = UserRole.HOST,
                        displayName = "Vesu Host",
                        branch = RestaurantBranch.VESU
                    )
                } else {
                    PortalAuthResult.Failed("Incorrect password for Host.vesu.")
                }
                KITCHEN_BHATAR.lowercase() -> if (passwordOk) {
                    PortalAuthResult.Unlocked(
                        role = UserRole.KITCHEN,
                        displayName = "Bhatar Kitchen",
                        branch = RestaurantBranch.BHATAR
                    )
                } else {
                    PortalAuthResult.Failed("Incorrect password for Kitchen.bhatar.")
                }
                HOST_BHATAR.lowercase() -> if (passwordOk) {
                    PortalAuthResult.Unlocked(
                        role = UserRole.HOST,
                        displayName = "Bhatar Host",
                        branch = RestaurantBranch.BHATAR
                    )
                } else {
                    PortalAuthResult.Failed("Incorrect password for Host.bhatar.")
                }
                OWNER_USER.lowercase() -> if (passwordOk) {
                    PortalAuthResult.Unlocked(
                        role = UserRole.OWNER,
                        displayName = "Owner • All Branches",
                        branch = null
                    )
                } else {
                    PortalAuthResult.Failed("Incorrect password for owner portal.")
                }
                else -> PortalAuthResult.Failed("Unknown staff account.")
            }
        }

        // Customer Login (email + customer-chosen dining session password)
        if (!EMAIL_REGEX.matches(identifier)) {
            return PortalAuthResult.Failed(
                "Enter a valid email, or staff username (Kitchen.vesu, Host.vesu, Kitchen.bhatar, Host.bhatar, owner)."
            )
        }
        if (password.length < 4) {
            return PortalAuthResult.Failed("Please set a password with at least 4 characters for your dining session.")
        }

        val derivedName = identifier.substringBefore("@")
            .replace(Regex("[._\\-]+"), " ")
            .trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { part ->
                part.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            }
            .ifBlank { "Guest" }
            .take(80)

        return PortalAuthResult.Unlocked(
            role = UserRole.CUSTOMER,
            displayName = derivedName,
            branch = null,
            customerEmail = identifier
        )
    }

    private fun sha256(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }
}
