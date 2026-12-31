package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.Employee
import com.example.data.EmployeeLeave
import com.example.data.GeetaManagementRepository
import com.example.data.ShiftType
import com.example.data.StaffRole
import com.example.ui.theme.CardamomContainer
import com.example.ui.theme.CardamomTertiary
import com.example.ui.theme.DeepSpiceSecondary
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.TurmericContainer
import com.example.ui.theme.TurmericGold

private enum class StaffSalaryFilter(val label: String) {
    ALL("All Staff"),
    PAID("Salary Paid"),
    PENDING("Not Paid")
}

@Composable
fun HostStaffTab(
    employees: List<Employee>,
    leaves: List<EmployeeLeave>,
    onSaveEmployee: (
        existingId: String?,
        name: String,
        role: StaffRole,
        shift: ShiftType,
        shiftTiming: String,
        monthlySalaryInr: Long,
        phone: String?,
        salaryPaid: Boolean,
        lastPaidMonth: String?
    ) -> Unit,
    onToggleSalaryPaid: (employee: Employee, paid: Boolean, netAmountInr: Long, recordAsExpense: Boolean) -> Unit,
    onDeleteEmployee: (employeeId: String, name: String) -> Unit,
    onLogLeave: (employee: Employee, leaveDate: String, reason: String, deductionInr: Long) -> Unit,
    onDeleteLeave: (leaveId: String) -> Unit
) {
    var filter by remember { mutableStateOf(StaffSalaryFilter.ALL) }
    var showAddEmployee by remember { mutableStateOf(false) }
    var editingEmployee by remember { mutableStateOf<Employee?>(null) }
    var leaveEmployee by remember { mutableStateOf<Employee?>(null) }
    var payDialogEmployee by remember { mutableStateOf<Employee?>(null) }

    val monthKey = remember { GeetaManagementRepository.currentMonthKey() }
    val monthLeaves = remember(leaves, monthKey) {
        leaves.filter { it.leaveDate.startsWith(monthKey) }
    }

    val paidCount = remember(employees) { employees.count { it.salaryPaid } }
    val unpaidCount = remember(employees) { employees.count { !it.salaryPaid } }
    val totalDeductionsThisMonth = remember(monthLeaves) { monthLeaves.sumOf { it.deductionInr } }

    val displayed = remember(employees, filter) {
        when (filter) {
            StaffSalaryFilter.ALL -> employees
            StaffSalaryFilter.PAID -> employees.filter { it.salaryPaid }
            StaffSalaryFilter.PENDING -> employees.filter { !it.salaryPaid }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Salary Summary KPI Card
        item {
            Card(
                shape = RoundedCornerShape(32.dp),
                colors = CardDefaults.cardColors(containerColor = DeepSpiceSecondary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Staff, Shifts & Payroll", style = MaterialTheme.typography.titleLarge, color = Color.White)
                            Text(
                                "Month: $monthKey • ${employees.size} total employees",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFF3DEC0)
                            )
                        }
                        Button(
                            onClick = { showAddEmployee = true },
                            colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.height(48.dp).testTag("host_add_employee_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Staff")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        StaffKpiPill("Paid", "$paidCount", Color(0xFF83D499), Modifier.weight(1f))
                        StaffKpiPill("Not Paid", "$unpaidCount", Color(0xFFFFB4AB), Modifier.weight(1f))
                        StaffKpiPill("Deducted", "₹$totalDeductionsThisMonth", TurmericGold, Modifier.weight(1.2f))
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StaffSalaryFilter.entries.forEach { option ->
                    FilterChip(
                        selected = filter == option,
                        onClick = { filter = option },
                        label = { Text(option.label) }
                    )
                }
            }
        }

        if (displayed.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Badge,
                    title = if (employees.isEmpty()) "No employees added yet" else "No staff matching filter",
                    subtitle = "Add Kitchen and Host employees with their shifts, monthly salary, leaves, and deductions."
                )
            }
        } else {
            items(displayed, key = { it.id }) { emp ->
                val empMonthLeaves = monthLeaves.filter { it.employeeId == emp.id }
                val empDeduction = empMonthLeaves.sumOf { it.deductionInr }
                val netPayable = (emp.monthlySalaryInr - empDeduction).coerceAtLeast(0L)

                Card(
                    shape = RoundedCornerShape(30.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(
                        1.dp,
                        if (emp.salaryPaid) CardamomTertiary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(emp.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "${StaffRole.safeValueOf(emp.role).label} • ${ShiftType.safeValueOf(emp.shift).label} Shift",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SaffronPrimary
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        emp.shiftTiming,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50.dp),
                                color = if (emp.salaryPaid) CardamomContainer else TurmericContainer
                            ) {
                                Text(
                                    text = if (emp.salaryPaid) "Paid" else "Not Paid",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (emp.salaryPaid) CardamomTertiary else Color(0xFF7A4E00),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        // Salary & Deduction Breakdown
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.background,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Base Salary", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("₹${emp.monthlySalaryInr}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                                Column {
                                    Text("Leaves (${empMonthLeaves.size}d)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("-₹$empDeduction", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Net Payable", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("₹$netPayable", style = MaterialTheme.typography.titleSmall, color = CardamomTertiary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Recorded Leaves List for this employee
                        if (empMonthLeaves.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "Leave Days This Month:",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                empMonthLeaves.forEach { leave ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "• ${leave.leaveDate}: ${leave.reason} (-₹${leave.deductionInr})",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = { onDeleteLeave(leave.id) }) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Remove leave entry",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { leaveEmployee = emp },
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.EventBusy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Log Leave", maxLines = 1)
                            }
                            Button(
                                onClick = {
                                    if (emp.salaryPaid) {
                                        onToggleSalaryPaid(emp, false, netPayable, false)
                                    } else {
                                        payDialogEmployee = emp
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (emp.salaryPaid) DeepSpiceSecondary else CardamomTertiary
                                ),
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier.weight(1.1f).height(48.dp)
                            ) {
                                Icon(
                                    if (emp.salaryPaid) Icons.Rounded.CheckCircle else Icons.Rounded.Payments,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (emp.salaryPaid) "Mark Unpaid" else "Pay ₹$netPayable", maxLines = 1)
                            }
                            IconButton(onClick = { editingEmployee = emp }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit ${emp.name}")
                            }
                            IconButton(onClick = { onDeleteEmployee(emp.id, emp.name) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Remove ${emp.name}",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddEmployee || editingEmployee != null) {
        AddEditEmployeeDialog(
            existing = editingEmployee,
            onDismiss = {
                showAddEmployee = false
                editingEmployee = null
            },
            onSave = { name, role, shift, timing, salary, phone, paid ->
                onSaveEmployee(
                    editingEmployee?.id,
                    name,
                    role,
                    shift,
                    timing,
                    salary,
                    phone,
                    paid,
                    editingEmployee?.lastPaidMonth
                )
                showAddEmployee = false
                editingEmployee = null
            }
        )
    }

    val leaveTarget = leaveEmployee
    if (leaveTarget != null) {
        LogEmployeeLeaveDialog(
            employee = leaveTarget,
            onDismiss = { leaveEmployee = null },
            onSave = { date, reason, deduction ->
                onLogLeave(leaveTarget, date, reason, deduction)
                leaveEmployee = null
            }
        )
    }

    val payTarget = payDialogEmployee
    if (payTarget != null) {
        val empDeduction = monthLeaves.filter { it.employeeId == payTarget.id }.sumOf { it.deductionInr }
        val netPay = (payTarget.monthlySalaryInr - empDeduction).coerceAtLeast(0L)
        var recordExpense by remember(payTarget.id) { mutableStateOf(true) }
        Dialog(onDismissRequest = { payDialogEmployee = null }) {
            Surface(shape = RoundedCornerShape(34.dp), color = MaterialTheme.colorScheme.background) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Confirm Salary Payment", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Pay ${payTarget.name} (${StaffRole.safeValueOf(payTarget.role).label})\n" +
                            "Base: ₹${payTarget.monthlySalaryInr} • Deductions: -₹$empDeduction\n" +
                            "Net Payable: ₹$netPay",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = recordExpense, onCheckedChange = { recordExpense = it })
                        Text("Also log ₹$netPay in Finance Expenditures", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { payDialogEmployee = null },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Cancel") }
                        Button(
                            onClick = {
                                onToggleSalaryPaid(payTarget, true, netPay, recordExpense)
                                payDialogEmployee = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CardamomTertiary),
                            modifier = Modifier.weight(1.2f).height(48.dp)
                        ) { Text("Mark Paid") }
                    }
                }
            }
        }
    }
}

@Composable
private fun StaffKpiPill(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White.copy(alpha = 0.12f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = valueColor, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFFF3DEC0))
        }
    }
}

@Composable
private fun AddEditEmployeeDialog(
    existing: Employee?,
    onDismiss: () -> Unit,
    onSave: (String, StaffRole, ShiftType, String, Long, String?, Boolean) -> Unit
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var role by remember(existing?.id) { mutableStateOf(StaffRole.safeValueOf(existing?.role)) }
    var shift by remember(existing?.id) { mutableStateOf(ShiftType.safeValueOf(existing?.shift)) }
    var timing by remember(existing?.id) {
        mutableStateOf(existing?.shiftTiming ?: ShiftType.FULL_DAY.defaultTiming)
    }
    var salaryText by remember(existing?.id) {
        mutableStateOf(existing?.monthlySalaryInr?.takeIf { it > 0 }?.toString().orEmpty())
    }
    var phone by remember(existing?.id) { mutableStateOf(existing?.phone.orEmpty()) }
    var salaryPaid by remember(existing?.id) { mutableStateOf(existing?.salaryPaid ?: false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(34.dp), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (existing == null) "Add Employee" else "Edit Employee",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close employee dialog")
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80); errorMsg = null },
                    label = { Text("Employee Name *") },
                    placeholder = { Text("e.g. Suresh Sharma") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("employee_name_input")
                )

                Text("Role / Station", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StaffRole.entries.forEach { r ->
                        FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.label) })
                    }
                }

                Text("Shift", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShiftType.entries.forEach { s ->
                        FilterChip(
                            selected = shift == s,
                            onClick = {
                                shift = s
                                timing = s.defaultTiming
                            },
                            label = { Text(s.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = timing,
                    onValueChange = { timing = it.take(40) },
                    label = { Text("Shift Timing") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = salaryText,
                        onValueChange = { salaryText = it.filter(Char::isDigit).take(7) },
                        label = { Text("Monthly Salary (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("employee_salary_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it.take(20) },
                        label = { Text("Phone (Opt)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Salary Paid This Month?", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = salaryPaid, onCheckedChange = { salaryPaid = it })
                }

                if (errorMsg != null) {
                    Text(errorMsg.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Button(
                    onClick = {
                        if (name.trim().isEmpty()) {
                            errorMsg = "Please enter the employee's name."
                        } else {
                            onSave(name, role, shift, timing, salaryText.toLongOrNull() ?: 0L, phone.ifBlank { null }, salaryPaid)
                        }
                    },
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_employee_button")
                ) {
                    Text(if (existing == null) "Save Employee" else "Update Employee")
                }
            }
        }
    }
}

@Composable
private fun LogEmployeeLeaveDialog(
    employee: Employee,
    onDismiss: () -> Unit,
    onSave: (String, String, Long) -> Unit
) {
    val suggestedDeduction = remember(employee.monthlySalaryInr) {
        (employee.monthlySalaryInr / 30L).coerceAtLeast(0L)
    }
    var dateText by remember { mutableStateOf(GeetaManagementRepository.currentDateString()) }
    var reason by remember { mutableStateOf("") }
    var deductionText by remember { mutableStateOf(suggestedDeduction.toString()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(34.dp), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Log Leave", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "${employee.name} • ${StaffRole.safeValueOf(employee.role).label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close leave dialog")
                    }
                }

                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it.take(10) },
                    label = { Text("Leave Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("leave_date_input")
                )

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(160) },
                    label = { Text("Reason") },
                    placeholder = { Text("Sick leave, family function, personal...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("leave_reason_input")
                )

                OutlinedTextField(
                    value = deductionText,
                    onValueChange = { deductionText = it.filter(Char::isDigit).take(6) },
                    label = { Text("Salary Deduction (₹)") },
                    supportingText = { Text("Suggested 1-day rate: ₹$suggestedDeduction") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("leave_deduction_input")
                )

                Button(
                    onClick = {
                        onSave(
                            dateText,
                            reason.ifBlank { "Personal Leave" },
                            deductionText.toLongOrNull() ?: 0L
                        )
                    },
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_leave_button")
                ) {
                    Text("Save Leave & Deduct")
                }
            }
        }
    }
}
