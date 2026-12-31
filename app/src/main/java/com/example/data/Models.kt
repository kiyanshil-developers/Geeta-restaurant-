package com.example.data

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val label: String) {
    CUSTOMER("Customer"),
    KITCHEN("Kitchen"),
    HOST("Host"),
    OWNER("Owner");

    companion object {
        fun safeValueOf(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: CUSTOMER
    }
}

enum class RestaurantBranch(
    val label: String,
    val workspaceId: String,
    val subtitle: String
) {
    VESU(
        label = "Vesu",
        workspaceId = "geetha_vesu",
        subtitle = "Geetha Restaurant — Vesu Branch"
    ),
    BHATAR(
        label = "Bhatar",
        workspaceId = "geetha_bhatar",
        subtitle = "Geetha Restaurant — Bhatar Branch"
    );

    companion object {
        fun fromRaw(raw: String?): RestaurantBranch? {
            val normalized = raw?.trim()?.lowercase().orEmpty()
            return when {
                normalized == "vesu" || normalized == "geetha_vesu" -> VESU
                normalized == "bhatar" || normalized == "geetha_bhatar" -> BHATAR
                else -> null
            }
        }
    }
}

enum class MenuCategory(val label: String) {
    SPECIALS("Chef's Specials"),
    SOUTH_INDIAN("South Indian"),
    NORTH_INDIAN("North Indian"),
    BREADS_RICE("Breads & Rice"),
    STARTERS("Starters"),
    BEVERAGES_SWEETS("Drinks & Sweets");

    companion object {
        fun safeValueOf(raw: String?): MenuCategory =
            entries.firstOrNull { it.name == raw } ?: SPECIALS
    }
}

enum class SpiceLevel(val label: String) {
    MILD("Mild"),
    MEDIUM("Medium"),
    SPICY("Spicy");

    companion object {
        fun safeValueOf(raw: String?): SpiceLevel =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class TableStatus(val label: String) {
    AVAILABLE("Available"),
    ACTIVE("Dining"),
    BILL_REQUESTED("Bill Requested"),
    PAID("Paid");

    companion object {
        fun safeValueOf(raw: String?): TableStatus =
            entries.firstOrNull { it.name == raw } ?: AVAILABLE
    }
}

enum class OrderStatus(val label: String, val stepIndex: Int) {
    RECEIVED("Received", 0),
    ACCEPTED("Accepted", 1),
    COOKING("Cooking", 2),
    READY("Ready", 3),
    SERVED("Served", 4);

    fun nextKitchenStep(): OrderStatus? = when (this) {
        RECEIVED -> ACCEPTED
        ACCEPTED -> COOKING
        COOKING -> READY
        READY -> SERVED
        SERVED -> null
    }

    companion object {
        fun safeValueOf(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: RECEIVED
    }
}

enum class PaymentMethod(val label: String) {
    PENDING("Pending"),
    CASH("Cash"),
    ONLINE_UPI("Online UPI");

    companion object {
        fun safeValueOf(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class PaymentStatus(val label: String) {
    OPEN("Open"),
    AWAITING_HOST("Awaiting Host"),
    PAID("Paid");

    companion object {
        fun safeValueOf(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class ExpenseCategory(val label: String) {
    INGREDIENTS("Ingredients"),
    UTILITIES("Utilities"),
    RENT("Rent"),
    SALARY("Salaries"),
    MAINTENANCE("Maintenance"),
    OTHER("Other");

    companion object {
        fun safeValueOf(raw: String?): ExpenseCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class StaffRole(val label: String) {
    KITCHEN("Kitchen"),
    HOST("Host"),
    SERVICE("Service"),
    HELPER("Helper");

    companion object {
        fun safeValueOf(raw: String?): StaffRole =
            entries.firstOrNull { it.name == raw } ?: KITCHEN
    }
}

enum class ShiftType(val label: String, val defaultTiming: String) {
    MORNING("Morning", "8:00 AM – 4:00 PM"),
    EVENING("Evening", "4:00 PM – 11:30 PM"),
    FULL_DAY("Full Day", "10:00 AM – 10:30 PM");

    companion object {
        fun safeValueOf(raw: String?): ShiftType =
            entries.firstOrNull { it.name == raw } ?: FULL_DAY
    }
}

enum class HelpTopic(val label: String) {
    WAITER("Call Waiter"),
    WATER("Drinking Water"),
    CUTLERY("Extra Cutlery / Tissues"),
    BILL_HELP("Bill / Payment Help"),
    CLEANING("Clean Table"),
    OTHER("Other Help");

    companion object {
        fun safeValueOf(raw: String?): HelpTopic =
            entries.firstOrNull { it.name == raw } ?: WAITER
    }
}

enum class HelpRequestStatus(val label: String) {
    PENDING("Pending"),
    ACKNOWLEDGED("On the Way"),
    RESOLVED("Resolved");

    companion object {
        fun safeValueOf(raw: String?): HelpRequestStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Guest",
    val preferredRole: String = UserRole.CUSTOMER.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MenuItem(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val category: String = MenuCategory.SPECIALS.name,
    val description: String = "",
    val priceInr: Long = 0L,
    val prepMinutes: Long = 15L,
    val spiceLevel: String = SpiceLevel.MEDIUM.name,
    val jainAvailable: Boolean = true,
    val available: Boolean = true,
    val photoKey: String = "hero",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DiningTable(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val tableNumber: Long = 1L,
    val seats: Long = 4L,
    val status: String = TableStatus.AVAILABLE.name,
    val guestName: String? = null,
    val guestPhone: String? = null,
    val currentBillId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderItem(
    val menuItemId: String = "",
    val name: String = "",
    val unitPriceInr: Long = 0L,
    val quantity: Long = 1L,
    val spiceNote: String = "Regular",
    val jainRequested: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val tableNumber: Long = 1L,
    val guestName: String = "Guest",
    val guestPhone: String? = null,
    val items: List<OrderItem> = emptyList(),
    val status: String = OrderStatus.RECEIVED.name,
    val totalInr: Long = 0L,
    val billed: Boolean = false,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Bill(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val tableNumber: Long = 1L,
    val orderIds: List<String> = emptyList(),
    val subtotalInr: Long = 0L,
    val taxInr: Long = 0L,
    val tipInr: Long = 0L,
    val grandTotalInr: Long = 0L,
    val paymentMethod: String = PaymentMethod.PENDING.name,
    val paymentStatus: String = PaymentStatus.OPEN.name,
    val upiUri: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Expense(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val title: String = "",
    val category: String = ExpenseCategory.INGREDIENTS.name,
    val amountInr: Long = 0L,
    val expenseDate: String = "",
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Employee(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val role: String = StaffRole.KITCHEN.name,
    val shift: String = ShiftType.FULL_DAY.name,
    val shiftTiming: String = ShiftType.FULL_DAY.defaultTiming,
    val monthlySalaryInr: Long = 0L,
    val phone: String? = null,
    val salaryPaid: Boolean = false,
    val lastPaidMonth: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EmployeeLeave(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val employeeId: String = "",
    val employeeName: String = "",
    val leaveDate: String = "",
    val reason: String = "",
    val deductionInr: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HelpRequest(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val tableNumber: Long = 1L,
    val guestName: String = "Guest",
    val topic: String = HelpTopic.WAITER.name,
    val message: String? = null,
    val status: String = HelpRequestStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CartLine(
    val item: MenuItem,
    val quantity: Int,
    val spiceNote: String = item.spiceLevel.let { SpiceLevel.safeValueOf(it).label },
    val jainRequested: Boolean = false
) {
    val lineTotalInr: Long get() = item.priceInr * quantity
}

data class RestaurantBranchInfo(
    val id: String,
    val name: String,
    val city: String,
    val address: String,
    val hours: String,
    val highlights: String,
    val mapsQuery: String
)

data class DishPhotoOption(val key: String, val label: String)

object DishPhotoCatalog {
    val options = listOf(
        DishPhotoOption("dosa", "Masala Dosa"),
        DishPhotoOption("paneer", "Paneer Curry"),
        DishPhotoOption("idli", "Idli Vada"),
        DishPhotoOption("uttappam", "Uttappam"),
        DishPhotoOption("kolhapuri", "Veg Kolhapuri"),
        DishPhotoOption("dal", "Dal Tadka"),
        DishPhotoOption("naan", "Butter Naan"),
        DishPhotoOption("jeera_rice", "Jeera Rice"),
        DishPhotoOption("manchurian", "Veg Manchurian"),
        DishPhotoOption("filter_coffee", "Filter Coffee"),
        DishPhotoOption("kaju_anjeer", "Kaju Anjeer Shake"),
        DishPhotoOption("chaas", "Masala Chaas"),
        DishPhotoOption("gulab_jamun", "Gulab Jamun"),
        DishPhotoOption("hero", "Royal Thali / Hero")
    )

    @DrawableRes
    fun drawableFor(photoKey: String, itemId: String = ""): Int {
        // Ensure legacy Firestore docs mapped to generic keys show exact matching photos
        val resolvedKey = when (itemId) {
            "butter_naan" -> "naan"
            "dal_tadka" -> "dal"
            "jeera_rice" -> "jeera_rice"
            "veg_manchurian_dry" -> "manchurian"
            "filter_coffee" -> "filter_coffee"
            "kaju_anjeer_shake" -> "kaju_anjeer"
            "masala_chaas" -> "chaas"
            "gulab_jamun" -> "gulab_jamun"
            "onion_tomato_uttappam" -> "uttappam"
            "veg_kolhapuri" -> "kolhapuri"
            else -> photoKey
        }
        return when (resolvedKey) {
            "dosa" -> R.drawable.img_masala_dosa
            "paneer" -> R.drawable.img_paneer_butter_masala
            "idli" -> R.drawable.img_idli_thali
            "naan" -> R.drawable.img_butter_naan
            "dal" -> R.drawable.img_dal_tadka
            "jeera_rice" -> R.drawable.img_jeera_rice
            "manchurian" -> R.drawable.img_veg_manchurian
            "filter_coffee" -> R.drawable.img_filter_coffee
            "kaju_anjeer" -> R.drawable.img_kaju_anjeer_shake
            "chaas" -> R.drawable.img_masala_chaas
            "gulab_jamun" -> R.drawable.img_gulab_jamun
            "uttappam" -> R.drawable.img_uttappam
            "kolhapuri" -> R.drawable.img_veg_kolhapuri
            else -> R.drawable.img_hero_banner
        }
    }
}

object SeedMenuData {
    val branches = listOf(
        RestaurantBranchInfo(
            id = "surat_vesu",
            name = "Geetha Restaurant — Vesu",
            city = "Surat, Gujarat",
            address = "Vesu Main Road, Near VIP Plaza, Surat",
            hours = "11:00 AM – 11:00 PM Daily",
            highlights = "Pure Veg • Punjabi • South Indian • Family Dining",
            mapsQuery = "Geetha Restaurant Vesu Surat Gujarat"
        ),
        RestaurantBranchInfo(
            id = "surat_bhatar",
            name = "Geetha Restaurant — Bhatar",
            city = "Surat, Gujarat",
            address = "Bhatar Main Road, Near Althan Cross Road, Surat",
            hours = "11:00 AM – 11:30 PM Daily",
            highlights = "Pure Veg • Mysore Dosa • Jain Friendly",
            mapsQuery = "Geetha Restaurant Bhatar Surat Gujarat"
        )
    )

    val items: List<MenuItem> = listOf(
        MenuItem(
            id = "mysore_masala_dosa",
            name = "Mysore Masala Dosa",
            category = MenuCategory.SPECIALS.name,
            description = "Crisp ghee-roasted dosa layered with spiced red chutney and potato masala, served with sambar and coconut chutney.",
            priceInr = 165,
            prepMinutes = 12,
            spiceLevel = SpiceLevel.MEDIUM.name,
            jainAvailable = true,
            available = true,
            photoKey = "dosa"
        ),
        MenuItem(
            id = "paneer_butter_masala",
            name = "Paneer Butter Masala",
            category = MenuCategory.SPECIALS.name,
            description = "Soft cottage cheese simmered in velvety saffron-tomato cashew gravy finished with cultured butter and cream.",
            priceInr = 285,
            prepMinutes = 18,
            spiceLevel = SpiceLevel.MILD.name,
            jainAvailable = true,
            available = true,
            photoKey = "paneer"
        ),
        MenuItem(
            id = "idli_vada_combo",
            name = "Idli Vada Sambar Combo",
            category = MenuCategory.SOUTH_INDIAN.name,
            description = "Two cloud-soft steamed idlis and one crisp golden medu vada with piping hot sambar and dual chutneys.",
            priceInr = 135,
            prepMinutes = 8,
            spiceLevel = SpiceLevel.MILD.name,
            jainAvailable = true,
            available = true,
            photoKey = "idli"
        ),
        MenuItem(
            id = "cheese_butter_dosa",
            name = "Cheese Butter Masala Dosa",
            category = MenuCategory.SOUTH_INDIAN.name,
            description = "Paper-thin dosa generously topped with melted cheese, golden butter, and spiced potato filling.",
            priceInr = 195,
            prepMinutes = 12,
            spiceLevel = SpiceLevel.MILD.name,
            jainAvailable = true,
            available = true,
            photoKey = "dosa"
        ),
        MenuItem(
            id = "onion_tomato_uttappam",
            name = "Onion Tomato Uttappam",
            category = MenuCategory.SOUTH_INDIAN.name,
            description = "Thick savory rice-lentil pancake topped with charred tomatoes, sweet onions, green chillies, and coriander.",
            priceInr = 155,
            prepMinutes = 14,
            spiceLevel = SpiceLevel.MEDIUM.name,
            jainAvailable = false,
            available = true,
            photoKey = "uttappam"
        ),
        MenuItem(
            id = "geeta_special_veg",
            name = "Geeta Special Subzi",
            category = MenuCategory.NORTH_INDIAN.name,
            description = "House signature medley of paneer, cashews, and seasonal vegetables in a rich aromatic saffron-almond gravy.",
            priceInr = 310,
            prepMinutes = 20,
            spiceLevel = SpiceLevel.MEDIUM.name,
            jainAvailable = true,
            available = true,
            photoKey = "paneer"
        ),
        MenuItem(
            id = "kaju_paneer_masala",
            name = "Kaju Paneer Masala",
            category = MenuCategory.NORTH_INDIAN.name,
            description = "Roasted whole cashews and tender paneer cubes folded into a delicately spiced tomato-cream curry.",
            priceInr = 325,
            prepMinutes = 18,
            spiceLevel = SpiceLevel.MILD.name,
            jainAvailable = true,
            available = true,
            photoKey = "paneer"
        ),
        MenuItem(
            id = "veg_kolhapuri",
            name = "Veg Kolhapuri",
            category = MenuCategory.NORTH_INDIAN.name,
            description = "Fiery Maharashtrian-style mixed vegetable curry tempered with roasted coconut, sesame, and red chillies.",
            priceInr = 250,
            prepMinutes = 16,
            spiceLevel = SpiceLevel.SPICY.name,
            jainAvailable = false,
            available = true,
            photoKey = "kolhapuri"
        ),
        MenuItem(
            id = "dal_tadka",
            name = "Yellow Dal Tadka",
            category = MenuCategory.NORTH_INDIAN.name,
            description = "Slow-cooked toor and moong lentils crowned with sizzling ghee, cumin, curry leaves, and dried red chilli.",
            priceInr = 195,
            prepMinutes = 12,
            spiceLevel = SpiceLevel.MILD.name,
            jainAvailable = true,
            available = true,
            photoKey = "dal"
        ),
        MenuItem(
            id = "butter_naan",
            name = "Tandoori Butter Naan",
            category = MenuCategory.BREADS_RICE.name,
            description = "Fluffy leavened flatbread blistered inside our clay tandoor and brushed with melted butter.",
            priceInr = 65,
            prepMinutes = 8,
            spiceLevel = SpiceLevel.MILD.name,
            jainAvailable = true,
            available = true,
            photoKey = "naan"
        ),
        MenuItem(
            id = "jeera_rice",
            name = "Aromatic Jeera Rice",
            category = MenuCategory.BREADS_RICE.name,
            description = "Long-grain aged basmati steamed with roasted cumin seeds, ghee, and fresh coriander leaves.",
            priceInr = 165,
            prepMinutes = 10,
            spiceLevel = SpiceLevel.MILD.name,
            jainAvailable = true,
            available = true,
            photoKey = "jeera_rice"
        ),
        MenuItem(
            id = "veg_manchurian_dry",
            name = "Crispy Veg Manchurian",
            category = MenuCategory.STARTERS.name,
            description = "Golden veggie dumplings tossed in tangy soy-ginger glaze with bell peppers and spring greens.",
            priceInr = 185,
            prepMinutes = 14,
            spiceLevel = SpiceLevel.MEDIUM.name,
            jainAvailable = true,
            available = true,
            photoKey = "manchurian"
        ),
        MenuItem(
            id = "filter_coffee",
            name = "Brass Tumbler Filter Coffee",
            category = MenuCategory.BEVERAGES_SWEETS.name,
            description = "Freshly brewed South Indian chicory-coffee decoction frothed with creamy hot milk in brass davara.",
            priceInr = 85,
            prepMinutes = 5,
            spiceLevel = SpiceLevel.MILD.name,
            jainAvailable = true,
            available = true,
            photoKey = "filter_coffee"
        ),
        MenuItem(
            id = "kaju_anjeer_shake",
            name = "Kaju Anjeer Milkshake",
            category = MenuCategory.BEVERAGES_SWEETS.name,
            description = "Signature thick milkshake blended with sweet figs, roasted cashews, chilled milk, and saffron strands.",
            priceInr = 160,
            prepMinutes = 6,
            spiceLevel = SpiceLevel.MILD.name,
            jainAvailable = true,
            available = true,
            photoKey = "kaju_anjeer"
        ),
        MenuItem(
            id = "masala_chaas",
            name = "Roasted Cumin Buttermilk",
            category = MenuCategory.BEVERAGES_SWEETS.name,
            description = "Refreshing chilled buttermilk churned with roasted jeera, black salt, mint, and fresh coriander.",
            priceInr = 55,
            prepMinutes = 4,
            spiceLevel = SpiceLevel.MILD.name,
            jainAvailable = true,
            available = true,
            photoKey = "chaas"
        ),
        MenuItem(
            id = "gulab_jamun",
            name = "Warm Saffron Gulab Jamun",
            category = MenuCategory.BEVERAGES_SWEETS.name,
            description = "Soft khoya dumplings soaked in warm cardamom-rose sugar syrup, garnished with pistachio slivers.",
            priceInr = 110,
            prepMinutes = 5,
            spiceLevel = SpiceLevel.MILD.name,
            jainAvailable = true,
            available = true,
            photoKey = "gulab_jamun"
        )
    )
}
