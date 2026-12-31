package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.data.Bill
import com.example.data.Order
import com.example.data.PaymentMethod
import com.example.data.PaymentStatus
import com.example.data.RestaurantBranch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object WhatsAppInvoiceUtils {

    /**
     * Normalizes a customer phone string into digits suitable for wa.me links.
     * 10-digit Indian mobile numbers are prefixed with country code 91.
     */
    fun normalizeCustomerWhatsAppDigits(rawPhone: String?): String? {
        val digits = rawPhone?.filter { it.isDigit() }.orEmpty()
        return when {
            digits.length == 10 -> "91$digits"
            digits.length == 12 && digits.startsWith("91") -> digits
            else -> null
        }
    }

    /**
     * Formats an itemized Geetha Restaurant invoice message to send via WhatsApp.
     */
    fun buildInvoiceMessage(
        bill: Bill,
        orders: List<Order>,
        guestName: String?,
        guestPhone: String?,
        branch: RestaurantBranch = RestaurantBranch.VESU,
        overrideTipInr: Long? = null,
        overrideMethod: PaymentMethod? = null,
        overrideStatus: PaymentStatus? = null
    ): String {
        val method = overrideMethod ?: PaymentMethod.safeValueOf(bill.paymentMethod)
        val status = overrideStatus ?: PaymentStatus.safeValueOf(bill.paymentStatus)
        val tip = overrideTipInr ?: bill.tipInr
        val grandTotal = bill.subtotalInr + bill.taxInr + tip
        val cgst = bill.taxInr / 2
        val sgst = bill.taxInr - cgst
        val invoiceRef = bill.id.takeLast(6).uppercase(Locale.US).ifBlank { "GR${bill.tableNumber}" }
        val dateStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
            .format(bill.createdAt?.toDate() ?: Date())

        val matchedOrders = orders.filter { it.id in bill.orderIds }
            .ifEmpty { orders.filter { it.tableNumber == bill.tableNumber } }
        val lineItems = matchedOrders.flatMap { it.items }

        val resolvedGuest = guestName?.takeIf { it.isNotBlank() }
            ?: matchedOrders.firstOrNull { it.guestName.isNotBlank() }?.guestName
            ?: "Valued Guest"

        return buildString {
            appendLine("*GEETHA RESTAURANT — ${branch.label.uppercase(Locale.US)} BRANCH*")
            appendLine("_100% Pure Veg • North & South Indian_")
            appendLine("Official Bill Invoice #$invoiceRef")
            appendLine("------------------------------")
            appendLine("Date: $dateStr")
            appendLine("Table: ${bill.tableNumber}")
            appendLine("Guest: $resolvedGuest")
            if (!guestPhone.isNullOrBlank()) {
                appendLine("WhatsApp: $guestPhone")
            }
            appendLine("------------------------------")
            if (lineItems.isNotEmpty()) {
                appendLine("*Order Details:*")
                lineItems.forEach { item ->
                    val lineTotal = item.unitPriceInr * item.quantity
                    val jainTag = if (item.jainRequested) " (Jain)" else ""
                    appendLine("• ${item.quantity}x ${item.name}$jainTag — ₹$lineTotal")
                }
                appendLine("------------------------------")
            }
            appendLine("Subtotal: ₹${bill.subtotalInr}")
            appendLine("CGST (2.5%): ₹$cgst")
            appendLine("SGST (2.5%): ₹$sgst")
            if (tip > 0L) {
                appendLine("Tip: ₹$tip")
            }
            appendLine("*Grand Total: ₹$grandTotal*")
            appendLine("Payment Mode: ${method.label}")
            appendLine("Status: ${if (status == PaymentStatus.PAID) "PAID ✅" else status.label}")
            appendLine("------------------------------")
            append("Thank you for dining with Geetha Restaurant! Please visit again.")
        }
    }

    /**
     * Opens WhatsApp pre-filled with the customer's invoice targeting the customer's number.
     * Falls back to Android share sheet if no valid customer number is stored on the bill.
     */
    fun openWhatsAppInvoice(
        context: Context,
        customerPhone: String?,
        invoiceMessage: String
    ): Boolean {
        val digits = normalizeCustomerWhatsAppDigits(customerPhone)
        return try {
            if (digits != null) {
                val url = "https://wa.me/$digits?text=${Uri.encode(invoiceMessage)}"
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                Toast.makeText(
                    context,
                    "Opening WhatsApp invoice for $customerPhone",
                    Toast.LENGTH_SHORT
                ).show()
                true
            } else {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, invoiceMessage)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(
                    Intent.createChooser(shareIntent, "Send Geetha Restaurant Invoice").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
                Toast.makeText(
                    context,
                    "No valid customer phone found — choose WhatsApp to send invoice.",
                    Toast.LENGTH_SHORT
                ).show()
                true
            }
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "Unable to open WhatsApp on this device. Ensure WhatsApp or a browser is installed.",
                Toast.LENGTH_SHORT
            ).show()
            false
        }
    }
}
